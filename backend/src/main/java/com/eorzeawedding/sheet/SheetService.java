package com.eorzeawedding.sheet;

import com.eorzeawedding.admin.AdminAction;
import com.eorzeawedding.admin.AdminActionRepository;
import com.eorzeawedding.admin.AdminGuard;
import com.eorzeawedding.auth.AttemptLimiter;
import com.eorzeawedding.auth.EmailVerificationGuard;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.common.ProfanityFilter;
import com.eorzeawedding.sheet.SheetDtos.AdminSheetReport;
import com.eorzeawedding.sheet.SheetDtos.ApplicationView;
import com.eorzeawedding.sheet.SheetDtos.AppliedView;
import com.eorzeawedding.sheet.SheetDtos.ApplyRequest;
import com.eorzeawedding.sheet.SheetDtos.MyApplication;
import com.eorzeawedding.sheet.SheetDtos.ReportRequest;
import com.eorzeawedding.sheet.SheetDtos.Reveal;
import com.eorzeawedding.sheet.SheetDtos.SchemaResponse;
import com.eorzeawedding.sheet.SheetDtos.SheetPage;
import com.eorzeawedding.sheet.SheetDtos.SheetRequest;
import com.eorzeawedding.sheet.SheetDtos.MatchView;
import com.eorzeawedding.sheet.SheetDtos.SheetView;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 언약시트(모집글)와 지원.
 * 모집글에는 캐릭터명과 오픈카톡 링크가 보이지 않는다. 모집자가 지원을 수락하면 지원자에게는 모집자의
 * 캐릭터명과 링크를, 모집자에게는 지원자의 캐릭터명을 보여 준다.
 */
@Service
public class SheetService {

    public static final int MAX_SHEETS_PER_USER = 3;
    public static final int PAGE_SIZE = 20;
    private static final int NAME_MAX = 40;
    private static final int MESSAGE_MAX = 500;
    private static final int ACTION_LIMIT = 10;
    private static final Set<String> STATUSES = Set.of(Sheet.OPEN, Sheet.CONTACTING, Sheet.CLOSED);
    private static final Set<String> REPORT_REASONS = Set.of("contact", "money", "offline", "minor", "abuse", "other");
    private static final Pattern KAKAO = Pattern.compile("^https://open\\.kakao\\.com/[A-Za-z0-9/_\\-?=&.%]+$");
    private static final TypeReference<LinkedHashMap<String, Object>> CONTENT_TYPE = new TypeReference<>() {
    };

    private final SheetRepository sheets;
    private final SheetApplicationRepository applications;
    private final SheetReportRepository reports;
    private final EmailVerificationGuard verification;
    private final ProfanityFilter profanity;
    private final AttemptLimiter limiter;
    private final ObjectMapper mapper;
    private final AdminGuard adminGuard;
    private final AdminActionRepository adminActions;
    private final SheetPhotoService photoService;

    public SheetService(SheetRepository sheets, SheetApplicationRepository applications, SheetReportRepository reports,
                        EmailVerificationGuard verification, ProfanityFilter profanity, AttemptLimiter limiter,
                        ObjectMapper mapper, AdminGuard adminGuard, AdminActionRepository adminActions,
                        SheetPhotoService photoService) {
        this.sheets = sheets;
        this.applications = applications;
        this.reports = reports;
        this.verification = verification;
        this.profanity = profanity;
        this.limiter = limiter;
        this.mapper = mapper;
        this.adminGuard = adminGuard;
        this.adminActions = adminActions;
        this.photoService = photoService;
    }

    public SchemaResponse schema() {
        return new SchemaResponse(SheetSchema.sections(), SheetSchema.fields());
    }

    // ---- 목록과 보기 ----

    /** 목록. 종료한 글은 빼고, status=open 이면 지원을 받는 글만 보여 준다. */
    @Transactional(readOnly = true)
    public SheetPage list(Long userId, Map<String, String> params) {
        boolean onlyOpen = !"all".equals(params.get("status"));
        Map<String, Set<String>> filters = new LinkedHashMap<>();
        for (SheetSchema.Field f : SheetSchema.fields()) {
            String raw = params.get(f.key());
            if (f.searchable() && raw != null && !raw.isBlank()) {
                Set<String> values = new LinkedHashSet<>();
                for (String v : raw.split(",")) {
                    if (!v.isBlank()) {
                        values.add(v.trim());
                    }
                }
                filters.put(f.key(), values);
            }
        }
        Map<String, Object> viewerContent = myContent(userId);
        List<Sheet> matched = new ArrayList<>();
        for (Sheet s : sheets.findTop500ByPublishedTrueAndHiddenFalseAndStatusNotOrderByIdDesc(Sheet.CLOSED)) {
            if (onlyOpen && !Sheet.OPEN.equals(s.getStatus())) {
                continue;
            }
            Map<String, Object> content = parse(s);
            if (SheetSchema.matches(content, filters)) {
                matched.add(s);
            }
        }
        int page = Math.max(0, parseInt(params.get("page")));
        int from = Math.min(matched.size(), page * PAGE_SIZE);
        int to = Math.min(matched.size(), from + PAGE_SIZE);
        // 보여 줄 쪽만 상세 값(일치율, 사진)을 만든다.
        List<SheetView> items = new ArrayList<>();
        for (Sheet s : matched.subList(from, to)) {
            items.add(view(s, parse(s), userId, false, viewerContent));
        }
        return new SheetPage(items, page, PAGE_SIZE, matched.size());
    }

    @Transactional(readOnly = true)
    public List<SheetView> mine(Long userId) {
        List<SheetView> out = new ArrayList<>();
        for (Sheet s : sheets.findAllByOwnerIdOrderByIdDesc(userId)) {
            out.add(view(s, parse(s), userId, false));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public SheetView detail(Long userId, Long sheetId) {
        Sheet s = sheets.findById(sheetId).orElseThrow(SheetService::notFound);
        if (!s.getOwnerId().equals(userId)) {
            requireVisible(s);
        }
        return view(s, parse(s), userId, true);
    }

    // ---- 쓰기 ----

    @Transactional
    public SheetView create(Long userId, SheetRequest request) {
        verification.require(userId);
        if (sheets.countByOwnerId(userId) >= MAX_SHEETS_PER_USER) {
            throw new ApiException(HttpStatus.CONFLICT, "too_many_sheets",
                    "모집글은 " + MAX_SHEETS_PER_USER + "개까지 만들 수 있습니다. 쓰지 않는 글을 지워 주세요.");
        }
        Sheet s = new Sheet(userId);
        save(s, request, false);
        sheets.save(s);
        return view(s, parse(s), userId, true);
    }

    @Transactional
    public SheetView update(Long userId, Long sheetId, SheetRequest request) {
        verification.require(userId);
        Sheet s = owned(userId, sheetId);
        save(s, request, s.isPublished());
        return view(s, parse(s), userId, true);
    }

    @Transactional
    public SheetView publish(Long userId, Long sheetId) {
        verification.require(userId);
        Sheet s = owned(userId, sheetId);
        if (s.isHidden()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "sheet_hidden", "운영자가 숨긴 글이라 올릴 수 없습니다.");
        }
        requireReady(s, parse(s));
        s.setPublished(true);
        return view(s, parse(s), userId, true);
    }

    @Transactional
    public SheetView unpublish(Long userId, Long sheetId) {
        Sheet s = owned(userId, sheetId);
        s.setPublished(false);
        return view(s, parse(s), userId, true);
    }

    @Transactional
    public SheetView setStatus(Long userId, Long sheetId, String status) {
        Sheet s = owned(userId, sheetId);
        if (status == null || !STATUSES.contains(status)) {
            throw invalid("모집 상태가 올바르지 않습니다.");
        }
        s.setStatus(status);
        return view(s, parse(s), userId, true);
    }

    @Transactional
    public void delete(Long userId, Long sheetId) {
        Sheet s = owned(userId, sheetId);
        remove(s);
    }

    private void remove(Sheet s) {
        photoService.deleteAllOfSheet(s.getId());
        applications.deleteAllBySheet(s.getId());
        reports.deleteAllBySheet(s.getId());
        sheets.delete(s);
    }

    // ---- 지원 ----

    @Transactional
    public SheetView apply(Long userId, Long sheetId, ApplyRequest request) {
        verification.require(userId);
        Sheet s = sheets.findById(sheetId).orElseThrow(SheetService::notFound);
        requireVisible(s);
        if (s.getOwnerId().equals(userId)) {
            throw invalid("내 모집글에는 지원할 수 없습니다.");
        }
        if (!Sheet.OPEN.equals(s.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "sheet_not_open", "지금은 지원을 받지 않는 글입니다.");
        }
        if (!Boolean.TRUE.equals(request.adultConfirmed())) {
            throw invalid("성인 확인이 필요합니다.");
        }
        String name = clean(request.characterName());
        if (name == null || name.length() > NAME_MAX) {
            throw invalid("캐릭터명을 " + NAME_MAX + "자 이내로 적어 주세요.");
        }
        String message = clean(request.message());
        if (message != null && message.length() > MESSAGE_MAX) {
            throw invalid("지원 메시지는 " + MESSAGE_MAX + "자까지 쓸 수 있습니다.");
        }
        profanity.require(name, message);
        throttle("sheet-apply:" + userId);
        if (applications.findBySheetIdAndApplicantId(sheetId, userId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "already_applied", "이미 지원한 글입니다.");
        }
        applications.save(new SheetApplication(sheetId, userId, name, message));
        return view(s, parse(s), userId, true);
    }

    @Transactional
    public void withdraw(Long userId, Long sheetId) {
        SheetApplication a = applications.findBySheetIdAndApplicantId(sheetId, userId)
                .orElseThrow(SheetService::notFound);
        applications.delete(a);
    }

    @Transactional(readOnly = true)
    public List<ApplicationView> applicationsOf(Long userId, Long sheetId) {
        Sheet s = owned(userId, sheetId);
        List<ApplicationView> out = new ArrayList<>();
        for (SheetApplication a : applications.findAllBySheetIdOrderByIdDesc(s.getId())) {
            boolean accepted = SheetApplication.ACCEPTED.equals(a.getStatus());
            out.add(new ApplicationView(a.getId(), a.getStatus(), a.getMessage(),
                    accepted ? a.getCharacterName() : null, a.getCreatedAt()));
        }
        return out;
    }

    /** 지원을 수락한다. 모집글은 컨택중으로 바뀌어 새 지원을 받지 않는다. */
    @Transactional
    public ApplicationView accept(Long userId, Long sheetId, Long applicationId) {
        verification.require(userId);
        Sheet s = owned(userId, sheetId);
        SheetApplication a = applications.findByIdAndSheetId(applicationId, sheetId)
                .orElseThrow(SheetService::notFound);
        if (!SheetApplication.PENDING.equals(a.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "already_decided", "이미 처리한 지원서입니다.");
        }
        a.setStatus(SheetApplication.ACCEPTED);
        s.setStatus(Sheet.CONTACTING);
        return new ApplicationView(a.getId(), a.getStatus(), a.getMessage(), a.getCharacterName(), a.getCreatedAt());
    }

    @Transactional
    public ApplicationView decline(Long userId, Long sheetId, Long applicationId) {
        owned(userId, sheetId);
        SheetApplication a = applications.findByIdAndSheetId(applicationId, sheetId)
                .orElseThrow(SheetService::notFound);
        if (!SheetApplication.PENDING.equals(a.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "already_decided", "이미 처리한 지원서입니다.");
        }
        a.setStatus(SheetApplication.DECLINED);
        return new ApplicationView(a.getId(), a.getStatus(), a.getMessage(), null, a.getCreatedAt());
    }

    /** 내가 지원한 글. 수락됐으면 모집자의 캐릭터명과 오픈카톡 링크가 함께 온다. */
    @Transactional(readOnly = true)
    public List<AppliedView> applied(Long userId) {
        List<AppliedView> out = new ArrayList<>();
        for (SheetApplication a : applications.findAllByApplicantIdOrderByIdDesc(userId)) {
            Optional<Sheet> sheet = sheets.findById(a.getSheetId());
            if (sheet.isEmpty()) {
                continue;
            }
            out.add(new AppliedView(a.getId(), a.getStatus(), a.getMessage(), a.getCreatedAt(),
                    view(sheet.get(), parse(sheet.get()), userId, true)));
        }
        return out;
    }

    // ---- 신고와 운영 ----

    @Transactional
    public void report(Long userId, Long sheetId, ReportRequest request) {
        Sheet s = sheets.findById(sheetId).orElseThrow(SheetService::notFound);
        requireVisible(s);
        if (s.getOwnerId().equals(userId)) {
            throw invalid("내 모집글은 신고할 수 없습니다.");
        }
        if (request == null || request.reason() == null || !REPORT_REASONS.contains(request.reason())) {
            throw invalid("신고 사유를 골라 주세요.");
        }
        String detail = clean(request.detail());
        if (detail != null && detail.length() > 300) {
            throw invalid("신고 내용은 300자까지 쓸 수 있습니다.");
        }
        throttle("sheet-report:" + userId);
        if (reports.existsBySheetIdAndReporterId(sheetId, userId)) {
            return; // 같은 글을 다시 신고해도 한 번으로 센다.
        }
        reports.save(new SheetReport(sheetId, userId, request.reason(), detail));
    }

    @Transactional(readOnly = true)
    public List<AdminSheetReport> openReports(Long adminId) {
        adminGuard.require(adminId);
        List<AdminSheetReport> out = new ArrayList<>();
        for (SheetReport r : reports.findAllByStatusOrderByIdDesc(SheetReport.OPEN)) {
            Optional<Sheet> sheet = sheets.findById(r.getSheetId());
            if (sheet.isEmpty()) {
                continue;
            }
            out.add(new AdminSheetReport(r.getId(), r.getSheetId(), r.getReason(), r.getDetail(), r.getCreatedAt(),
                    sheet.get().isHidden(), parse(sheet.get())));
        }
        return out;
    }

    /** action: hide(글 숨김), delete(글 삭제), dismiss(신고만 닫음). */
    @Transactional
    public void act(Long adminId, Long reportId, String action) {
        adminGuard.require(adminId);
        SheetReport r = reports.findById(reportId).orElseThrow(SheetService::notFound);
        Instant now = Instant.now();
        if ("dismiss".equals(action)) {
            r.resolve(now);
            adminActions.save(new AdminAction(adminId, "sheet_report_dismiss", "sheet", r.getSheetId(), null, now));
            return;
        }
        if (!"hide".equals(action) && !"delete".equals(action)) {
            throw invalid("조치가 올바르지 않습니다.");
        }
        Optional<Sheet> sheet = sheets.findById(r.getSheetId());
        if (sheet.isPresent()) {
            if ("hide".equals(action)) {
                sheet.get().setHidden(true);
                for (SheetReport other : reports.findAllBySheetIdAndStatus(r.getSheetId(), SheetReport.OPEN)) {
                    other.resolve(now);
                }
            } else {
                remove(sheet.get());
            }
        } else {
            r.resolve(now);
        }
        adminActions.save(new AdminAction(adminId, "sheet_" + action, "sheet", r.getSheetId(), null, now));
    }

    @Transactional
    public void setHidden(Long adminId, Long sheetId, boolean hidden) {
        adminGuard.require(adminId);
        Sheet s = sheets.findById(sheetId).orElseThrow(SheetService::notFound);
        s.setHidden(hidden);
        adminActions.save(new AdminAction(adminId, hidden ? "sheet_hide" : "sheet_unhide", "sheet", sheetId, null,
                Instant.now()));
    }

    @Transactional(readOnly = true)
    public long openReportCount() {
        return reports.countByStatus(SheetReport.OPEN);
    }

    /** 탈퇴하는 회원의 모집글, 받은 지원서, 낸 지원서, 낸 신고를 지운다. */
    @Transactional
    public void deleteAllOf(Long userId) {
        photoService.deleteAllOfOwner(userId);
        applications.deleteAllOnSheetsOf(userId);
        reports.deleteAllOnSheetsOf(userId);
        sheets.deleteAllByOwner(userId);
        applications.deleteAllByApplicant(userId);
        reports.deleteAllByReporter(userId);
    }

    // ---- 내부 ----

    private void save(Sheet s, SheetRequest request, boolean mustBeComplete) {
        Map<String, Object> content = SheetSchema.normalize(request == null ? null : request.content());
        String name = request == null ? null : clean(request.characterName());
        if (name != null && name.length() > NAME_MAX) {
            throw invalid("캐릭터명은 " + NAME_MAX + "자까지 쓸 수 있습니다.");
        }
        String kakao = request == null ? null : clean(request.kakaoUrl());
        if (kakao != null && (kakao.length() > 300 || !KAKAO.matcher(kakao).matches())) {
            throw invalid("오픈카톡 링크는 https://open.kakao.com/ 으로 시작하는 주소만 쓸 수 있습니다.");
        }
        profanity.require(SheetSchema.textsOf(content));
        if (name != null) {
            profanity.require(name);
        }
        boolean adult = request != null && Boolean.TRUE.equals(request.adultConfirmed());
        String json;
        try {
            json = mapper.writeValueAsString(content);
        } catch (JsonProcessingException e) {
            throw invalid("저장하지 못했습니다.");
        }
        s.edit(json, name, kakao, adult);
        if (mustBeComplete) {
            requireReady(s, content);
        }
    }

    /** 올리려면 필수 항목, 캐릭터명, 오픈카톡 링크, 성인 확인이 모두 있어야 한다. */
    private void requireReady(Sheet s, Map<String, Object> content) {
        SheetSchema.requireComplete(content);
        if (s.getCharacterName() == null || s.getKakaoUrl() == null) {
            throw invalid("캐릭터명과 오픈카톡 링크를 적어 주세요.");
        }
        if (!s.isAdultConfirmed()) {
            throw invalid("성인 확인이 필요합니다.");
        }
    }

    private Sheet owned(Long userId, Long sheetId) {
        return sheets.findById(sheetId).filter(s -> s.getOwnerId().equals(userId)).orElseThrow(SheetService::notFound);
    }

    /** 올라와 있고 숨겨지지 않은 글만 다른 사람이 볼 수 있다. */
    private void requireVisible(Sheet s) {
        if (!s.isPublished() || s.isHidden()) {
            throw notFound();
        }
    }

    private SheetView view(Sheet s, Map<String, Object> content, Long viewerId, boolean full) {
        return view(s, content, viewerId, full, full ? myContent(viewerId) : null);
    }

    /** 보는 사람의 가장 최근 모집글 내용. 일치율을 견주는 기준이다. 없으면 null. */
    private Map<String, Object> myContent(Long viewerId) {
        List<Sheet> own = sheets.findAllByOwnerIdOrderByIdDesc(viewerId);
        return own.isEmpty() ? null : parse(own.get(0));
    }

    private SheetView view(Sheet s, Map<String, Object> content, Long viewerId, boolean full,
                           Map<String, Object> viewerContent) {
        boolean mine = s.getOwnerId().equals(viewerId);
        MyApplication mineApplication = null;
        Reveal reveal = null;
        if (!mine && full) {
            Optional<SheetApplication> a = applications.findBySheetIdAndApplicantId(s.getId(), viewerId);
            if (a.isPresent()) {
                SheetApplication app = a.get();
                mineApplication = new MyApplication(app.getId(), app.getStatus(), app.getMessage(), app.getCreatedAt());
                if (SheetApplication.ACCEPTED.equals(app.getStatus()) && !s.isHidden()) {
                    reveal = new Reveal(s.getCharacterName(), s.getKakaoUrl());
                }
            }
        }
        MatchView match = null;
        if (!mine && viewerContent != null) {
            SheetMatcher.Match m = SheetMatcher.compare(content, viewerContent);
            if (m != null) {
                match = new MatchView(m.matched(), m.total(), m.percent(), m.missed(), m.mustMissed());
            }
        }
        return new SheetView(s.getId(), mine, s.getStatus(), s.isPublished(), s.isHidden(), content,
                s.getCreatedAt(), s.getUpdatedAt(),
                mine ? s.getCharacterName() : null, mine ? s.getKakaoUrl() : null,
                mine ? Boolean.valueOf(s.isAdultConfirmed()) : null,
                mine ? Long.valueOf(applications.countBySheetId(s.getId())) : null,
                mineApplication, reveal, match, photoService.idsOf(s.getId()));
    }

    private Map<String, Object> parse(Sheet s) {
        try {
            return mapper.readValue(s.getContent(), CONTENT_TYPE);
        } catch (JsonProcessingException e) {
            return new LinkedHashMap<>();
        }
    }

    private void throttle(String key) {
        if (limiter.isBlocked(key, ACTION_LIMIT)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                    "잠시 뒤에 다시 시도해 주세요.");
        }
        limiter.record(key);
    }

    private static String clean(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static int parseInt(String s) {
        try {
            return s == null ? 0 : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "찾을 수 없습니다.");
    }
}
