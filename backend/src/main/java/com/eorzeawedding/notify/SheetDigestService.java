package com.eorzeawedding.notify;

import com.eorzeawedding.mail.MailSender;
import com.eorzeawedding.sheet.SavedSearch;
import com.eorzeawedding.sheet.SavedSearchRepository;
import com.eorzeawedding.sheet.Sheet;
import com.eorzeawedding.sheet.SheetBlockRepository;
import com.eorzeawedding.sheet.SheetSchema;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.eorzeawedding.sheet.SheetApplication;
import com.eorzeawedding.sheet.SheetApplicationRepository;
import com.eorzeawedding.sheet.SheetRepository;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 언약시트 알림 메일. 하루 한 번 보낸다.
 * (1) 최근 24시간에 새 지원을 받은 글쓴이에게 건수만, (2) 최근 24시간에 지원이 수락된 지원자에게 건수만,
 * (3) 저장해 둔 검색 조건에 맞는 새 모집글이 올라왔을 때 그 건수만 알린다.
 * 캐릭터명, 오픈카톡 링크, 지원 내용은 메일에 담지 않는다. 이메일 인증을 마쳤고 알림을 켠 사람에게만 보낸다.
 */
@Service
public class SheetDigestService {

    /** 서비스 이름. 메일 제목에 쓴다. 이름을 바꿀 때는 환경 변수 BRAND_NAME 만 바꾼다. */
    @Value("${app.brand-name:EORZEA WEDDING}")
    private String brand = "EORZEA WEDDING";

    private static final Logger log = LoggerFactory.getLogger(SheetDigestService.class);

    public record Result(int newApplications, int accepted, int sent) {
    }

    private final SheetApplicationRepository applications;
    private final SheetRepository sheets;
    private final UserRepository users;
    private final MailSender mail;
    private final SavedSearchRepository savedSearches;
    private final SheetBlockRepository blocks;
    private final ObjectMapper mapper;
    private final String siteUrl;

    public SheetDigestService(SheetApplicationRepository applications, SheetRepository sheets, UserRepository users,
                              MailSender mail, SavedSearchRepository savedSearches, SheetBlockRepository blocks,
                              ObjectMapper mapper, @Value("${app.site-url}") String siteUrl) {
        this.savedSearches = savedSearches;
        this.blocks = blocks;
        this.mapper = mapper;
        this.applications = applications;
        this.sheets = sheets;
        this.users = users;
        this.mail = mail;
        this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
    }

    @Transactional(readOnly = true)
    public Result send(Instant now) {
        Instant since = now.minus(Duration.ofHours(24));
        List<SheetApplication> fresh = applications.findAllByCreatedAtAfter(since);
        List<SheetApplication> accepted = applications.findAllByStatusAndDecidedAtAfter(SheetApplication.ACCEPTED, since);
        if (fresh.isEmpty() && accepted.isEmpty()) {
            return new Result(0, 0, sendSavedSearchMails(since));
        }

        // 글쓴이별 새 지원 건수
        Map<Long, Sheet> sheetById = sheets.findAllById(fresh.stream().map(SheetApplication::getSheetId).distinct().toList())
                .stream().collect(Collectors.toMap(Sheet::getId, Function.identity()));
        Map<Long, Integer> toOwner = new HashMap<>();
        int newCount = 0;
        for (SheetApplication a : fresh) {
            Sheet s = sheetById.get(a.getSheetId());
            if (s == null || s.isHidden()) {
                continue;
            }
            toOwner.merge(s.getOwnerId(), 1, Integer::sum);
            newCount++;
        }
        // 지원자별 수락 건수
        Map<Long, Integer> toApplicant = new HashMap<>();
        for (SheetApplication a : accepted) {
            toApplicant.merge(a.getApplicantId(), 1, Integer::sum);
        }

        Map<Long, User> userById = users.findAllById(
                java.util.stream.Stream.concat(toOwner.keySet().stream(), toApplicant.keySet().stream()).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));

        int sent = 0;
        for (Map.Entry<Long, Integer> e : toOwner.entrySet()) {
            User u = userById.get(e.getKey());
            if (!canSend(u)) {
                continue;
            }
            String body = "최근 24시간에 내 언약시트 모집글에 새 지원이 " + e.getValue() + "건 도착했습니다.\n\n"
                    + "지원자의 캐릭터명과 남긴 말은 메일에 담지 않았습니다. 아래 주소에서 확인하고 수락하거나 거절해 주세요.\n"
                    + siteUrl + "/sheets/mine\n\n" + footer();
            sent += trySend(u, "[" + brand + "] 언약시트 새 지원 " + e.getValue() + "건", body);
        }
        for (Map.Entry<Long, Integer> e : toApplicant.entrySet()) {
            User u = userById.get(e.getKey());
            if (!canSend(u)) {
                continue;
            }
            String body = "내가 낸 언약시트 지원 " + e.getValue() + "건이 수락되었습니다.\n\n"
                    + "상대의 캐릭터명과 오픈카톡 링크는 아래 주소의 '내가 지원한 글'에서 볼 수 있습니다. "
                    + "연락은 게임 안과 음성 채팅 안에서만 하고, 현실의 연락처나 금전은 주고받지 마세요.\n"
                    + siteUrl + "/sheets/mine\n\n" + footer();
            sent += trySend(u, "[" + brand + "] 언약시트 지원이 수락되었습니다", body);
        }
        sent += sendSavedSearchMails(since);
        log.info("언약시트 알림: 새 지원={} 수락={} 발송={}", newCount, accepted.size(), sent);
        return new Result(newCount, accepted.size(), sent);
    }

    private static final TypeReference<LinkedHashMap<String, Object>> CONTENT_TYPE = new TypeReference<>() {
    };

    /** 저장한 검색 조건에 맞는 새 모집글 건수를 사람마다 한 통으로 알린다. 보낸 메일 수를 돌려준다. */
    private int sendSavedSearchMails(Instant since) {
        List<Sheet> newSheets = sheets.findAllByPublishedTrueAndHiddenFalseAndStatusAndPublishedAtAfter(Sheet.OPEN, since);
        if (newSheets.isEmpty()) {
            return 0;
        }
        Map<Long, List<SavedSearch>> byUser = new LinkedHashMap<>();
        for (SavedSearch s : savedSearches.findAll()) {
            byUser.computeIfAbsent(s.getUserId(), k -> new java.util.ArrayList<>()).add(s);
        }
        Map<Long, User> userById = users.findAllById(byUser.keySet()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, Map<String, Object>> contents = new HashMap<>();
        for (Sheet s : newSheets) {
            try {
                contents.put(s.getId(), mapper.readValue(s.getContent(), CONTENT_TYPE));
            } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                contents.put(s.getId(), new LinkedHashMap<>());
            }
        }
        int sent = 0;
        for (Map.Entry<Long, List<SavedSearch>> e : byUser.entrySet()) {
            User u = userById.get(e.getKey());
            if (!canSend(u)) {
                continue;
            }
            Set<Long> blocked = new HashSet<>(blocks.blockedBy(u.getId()));
            blocked.addAll(blocks.blockersOf(u.getId()));
            StringBuilder lines = new StringBuilder();
            int total = 0;
            for (SavedSearch search : e.getValue()) {
                Map<String, Set<String>> filters = SheetSchema.filtersOf(SheetSchema.paramsOf(search.getQuery()));
                int count = 0;
                for (Sheet s : newSheets) {
                    if (s.getOwnerId().equals(u.getId()) || blocked.contains(s.getOwnerId())) {
                        continue;
                    }
                    if (SheetSchema.matches(contents.get(s.getId()), filters)) {
                        count++;
                    }
                }
                if (count > 0) {
                    lines.append("· ").append(search.getName()).append(": 새 모집글 ").append(count).append("건\n");
                    total += count;
                }
            }
            if (total == 0) {
                continue;
            }
            String body = "저장해 둔 검색 조건에 맞는 새 모집글이 올라왔습니다.\n\n" + lines + "\n"
                    + "모집글의 내용은 메일에 담지 않았습니다. 아래 주소에서 확인해 주세요.\n"
                    + siteUrl + "/sheets\n\n" + footer();
            sent += trySend(u, "[" + brand + "] 저장한 조건에 맞는 새 모집글 " + total + "건", body);
        }
        return sent;
    }

    private static boolean canSend(User u) {
        return u != null && u.isEmailVerified() && u.isSheetNotify() && !u.isSuspended();
    }

    private String footer() {
        return "이 메일을 그만 받으려면 계정 화면에서 '언약시트 메일 알림'을 끄세요. (" + siteUrl + "/account)";
    }

    private int trySend(User u, String subject, String body) {
        try {
            mail.send(u.getEmail(), subject, body);
            return 1;
        } catch (RuntimeException ex) {
            log.warn("언약시트 알림 메일을 보내지 못했습니다. userId={}", u.getId(), ex);
            return 0;
        }
    }
}
