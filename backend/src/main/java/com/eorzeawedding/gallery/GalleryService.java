package com.eorzeawedding.gallery;

import com.eorzeawedding.admin.AdminAction;
import com.eorzeawedding.admin.AdminActionRepository;
import com.eorzeawedding.admin.AdminGuard;
import com.eorzeawedding.auth.AttemptLimiter;
import com.eorzeawedding.auth.EmailVerificationGuard;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.common.ProfanityFilter;
import com.eorzeawedding.gallery.GalleryDtos.AdminGalleryReport;
import com.eorzeawedding.gallery.GalleryDtos.GalleryItem;
import com.eorzeawedding.gallery.GalleryDtos.GalleryPage;
import com.eorzeawedding.gallery.GalleryDtos.ReportRequest;
import com.eorzeawedding.image.ImageSanitizer;
import com.eorzeawedding.image.ImageStorage;
import com.eorzeawedding.image.ImageTypes;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/**
 * 스크린샷 갤러리. 로그인한 사람이 올리고 로그인한 사람이 본다. 올린 사람의 닉네임만 보이고,
 * 사진은 EXIF 를 지운 뒤 저장한다. 사람마다 30장까지. 운영자는 신고를 보고 사진을 숨기거나 지운다.
 */
@Service
public class GalleryService {

    public static final int PAGE_SIZE = 24;
    public static final int MAX_PER_USER = 30;
    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int CAPTION_MAX = 100;
    private static final Set<String> REPORT_REASONS = Set.of("privacy", "abuse", "ad", "other");

    public record Loaded(byte[] data, String contentType) {
    }

    private final GalleryPostRepository posts;
    private final GalleryReportRepository reports;
    private final ImageStorage storage;
    private final UserRepository users;
    private final EmailVerificationGuard verification;
    private final ProfanityFilter profanity;
    private final AttemptLimiter limiter;
    private final AdminGuard adminGuard;
    private final AdminActionRepository adminActions;

    public GalleryService(GalleryPostRepository posts, GalleryReportRepository reports, ImageStorage storage,
                          UserRepository users, EmailVerificationGuard verification, ProfanityFilter profanity,
                          AttemptLimiter limiter, AdminGuard adminGuard, AdminActionRepository adminActions) {
        this.posts = posts;
        this.reports = reports;
        this.storage = storage;
        this.users = users;
        this.verification = verification;
        this.profanity = profanity;
        this.limiter = limiter;
        this.adminGuard = adminGuard;
        this.adminActions = adminActions;
    }

    @Transactional(readOnly = true)
    public GalleryPage list(Long userId, int page) {
        Page<GalleryPost> result = posts.findAllByHiddenFalseOrderByIdDesc(PageRequest.of(Math.max(0, page), PAGE_SIZE));
        Map<Long, String> names = nicknames(result.getContent().stream().map(GalleryPost::getOwnerId).distinct().toList());
        List<GalleryItem> items = new ArrayList<>();
        for (GalleryPost p : result.getContent()) {
            items.add(item(p, names, userId));
        }
        return new GalleryPage(items, result.getNumber(), PAGE_SIZE, result.getTotalElements());
    }

    @Transactional
    public GalleryItem upload(Long userId, MultipartFile file, String caption, boolean noNameplate) {
        verification.require(userId);
        if (!noNameplate) {
            throw invalid("다른 사람이 알아볼 수 있는 이름표나 개인정보가 보이지 않는지 확인해 주세요.");
        }
        if (file == null || file.isEmpty()) {
            throw invalid("사진 파일을 선택해 주세요.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw invalid("사진은 5MB 이하만 올릴 수 있습니다.");
        }
        String text = clean(caption);
        if (text != null && text.length() > CAPTION_MAX) {
            throw invalid("설명은 " + CAPTION_MAX + "자까지 쓸 수 있습니다.");
        }
        profanity.require(text);
        throttle("gallery-upload:" + userId);
        if (posts.countByOwnerId(userId) >= MAX_PER_USER) {
            throw new ApiException(HttpStatus.CONFLICT, "too_many_photos",
                    "갤러리에는 " + MAX_PER_USER + "장까지 올릴 수 있습니다. 쓰지 않는 사진을 지워 주세요.");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw invalid("사진을 읽지 못했습니다.");
        }
        String type = ImageTypes.detect(data);
        if (type == null) {
            throw invalid("JPG, PNG, WebP 사진만 올릴 수 있습니다.");
        }
        data = ImageSanitizer.strip(type, data);
        String key = UUID.randomUUID().toString();
        storage.put(key, data);
        GalleryPost post;
        try {
            post = posts.save(new GalleryPost(userId, text, key, type, data.length));
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
        return item(post, nicknames(List.of(userId)), userId);
    }

    @Transactional
    public void delete(Long userId, Long postId) {
        GalleryPost p = posts.findById(postId).filter(x -> x.getOwnerId().equals(userId))
                .orElseThrow(GalleryService::notFound);
        remove(p);
    }

    /** 숨겨지지 않은 사진은 로그인한 누구나, 숨긴 사진은 올린 사람과 운영자만 본다. */
    @Transactional(readOnly = true)
    public Loaded load(Long userId, Long postId) {
        GalleryPost p = posts.findById(postId).orElseThrow(GalleryService::notFound);
        if (p.isHidden() && !p.getOwnerId().equals(userId) && !isAdmin(userId)) {
            throw notFound();
        }
        byte[] data = storage.get(p.getObjectKey());
        if (data == null) {
            throw notFound();
        }
        return new Loaded(data, p.getContentType());
    }

    @Transactional
    public void report(Long userId, Long postId, ReportRequest request) {
        GalleryPost p = posts.findById(postId).filter(x -> !x.isHidden()).orElseThrow(GalleryService::notFound);
        if (p.getOwnerId().equals(userId)) {
            throw invalid("내 사진은 신고할 수 없습니다.");
        }
        if (request == null || request.reason() == null || !REPORT_REASONS.contains(request.reason())) {
            throw invalid("신고 사유를 골라 주세요.");
        }
        String detail = clean(request.detail());
        if (detail != null && detail.length() > 300) {
            throw invalid("신고 내용은 300자까지 쓸 수 있습니다.");
        }
        throttle("gallery-report:" + userId);
        if (reports.existsByPostIdAndReporterId(postId, userId)) {
            return;
        }
        reports.save(new GalleryReport(postId, userId, request.reason(), detail));
    }

    // ---- 운영자 ----

    @Transactional(readOnly = true)
    public List<AdminGalleryReport> openReports(Long adminId) {
        adminGuard.require(adminId);
        List<AdminGalleryReport> out = new ArrayList<>();
        for (GalleryReport r : reports.findAllByStatusOrderByIdDesc(GalleryReport.OPEN)) {
            Optional<GalleryPost> post = posts.findById(r.getPostId());
            if (post.isEmpty()) {
                continue;
            }
            Map<Long, String> names = nicknames(List.of(post.get().getOwnerId()));
            out.add(new AdminGalleryReport(r.getId(), r.getPostId(), r.getReason(), r.getDetail(), r.getCreatedAt(),
                    post.get().getCaption(), names.getOrDefault(post.get().getOwnerId(), ""), post.get().isHidden()));
        }
        return out;
    }

    /** 숨겨 둔 사진 목록. 이의를 받아 다시 확인할 때 쓴다. */
    @Transactional(readOnly = true)
    public List<GalleryDtos.AdminHiddenPhoto> hiddenPhotos(Long adminId) {
        adminGuard.require(adminId);
        List<GalleryPost> hidden = posts.findTop200ByHiddenTrueOrderByIdDesc();
        Map<Long, String> names = nicknames(hidden.stream().map(GalleryPost::getOwnerId).distinct().toList());
        List<GalleryDtos.AdminHiddenPhoto> out = new ArrayList<>();
        for (GalleryPost p : hidden) {
            out.add(new GalleryDtos.AdminHiddenPhoto(p.getId(), p.getCaption(), names.getOrDefault(p.getOwnerId(), "")));
        }
        return out;
    }

    /** 숨긴 사진을 다시 보이게 하거나 숨긴다. 기록을 남긴다. */
    @Transactional
    public void setHidden(Long adminId, Long postId, boolean hidden) {
        adminGuard.require(adminId);
        GalleryPost post = posts.findById(postId).orElseThrow(GalleryService::notFound);
        post.setHidden(hidden);
        adminActions.save(new AdminAction(adminId, hidden ? "gallery_hide" : "gallery_unhide", "gallery", postId, null,
                Instant.now()));
    }

    /** action: hide(사진 숨김), delete(사진 삭제), dismiss(신고만 닫음). */
    @Transactional
    public void act(Long adminId, Long reportId, String action) {
        adminGuard.require(adminId);
        GalleryReport r = reports.findById(reportId).orElseThrow(GalleryService::notFound);
        Instant now = Instant.now();
        if ("dismiss".equals(action)) {
            r.resolve(now);
            adminActions.save(new AdminAction(adminId, "gallery_report_dismiss", "gallery", r.getPostId(), null, now));
            return;
        }
        if (!"hide".equals(action) && !"delete".equals(action)) {
            throw invalid("조치가 올바르지 않습니다.");
        }
        Optional<GalleryPost> post = posts.findById(r.getPostId());
        if (post.isPresent()) {
            if ("hide".equals(action)) {
                post.get().setHidden(true);
                for (GalleryReport other : reports.findAllByPostIdAndStatus(r.getPostId(), GalleryReport.OPEN)) {
                    other.resolve(now);
                }
            } else {
                remove(post.get());
            }
        } else {
            r.resolve(now);
        }
        adminActions.save(new AdminAction(adminId, "gallery_" + action, "gallery", r.getPostId(), null, now));
    }

    /** 탈퇴하는 회원의 사진, 받은 신고, 낸 신고를 지운다. 파일은 저장이 확정된 뒤 지운다. */
    @Transactional
    public void deleteAllOf(Long userId) {
        List<String> keys = posts.findAllByOwnerId(userId).stream().map(GalleryPost::getObjectKey).toList();
        reports.deleteAllOnPostsOf(userId);
        posts.deleteAllByOwner(userId);
        reports.deleteAllByReporter(userId);
        deleteFilesAfterCommit(keys);
    }

    // ---- 내부 ----

    private void remove(GalleryPost p) {
        reports.deleteAllByPost(p.getId());
        posts.delete(p);
        deleteFilesAfterCommit(List.of(p.getObjectKey()));
    }

    private void deleteFilesAfterCommit(List<String> keys) {
        if (keys.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    keys.forEach(storage::delete);
                }
            });
        } else {
            keys.forEach(storage::delete);
        }
    }

    private boolean isAdmin(Long userId) {
        try {
            adminGuard.require(userId);
            return true;
        } catch (ApiException e) {
            return false;
        }
    }

    private GalleryItem item(GalleryPost p, Map<Long, String> names, Long viewerId) {
        return new GalleryItem(p.getId(), p.getCaption(), names.getOrDefault(p.getOwnerId(), ""), p.getCreatedAt(),
                p.getOwnerId().equals(viewerId));
    }

    private Map<Long, String> nicknames(List<Long> ids) {
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return users.findAllById(ids).stream().collect(Collectors.toMap(User::getId, User::getNickname, (a, b) -> a));
    }

    private void throttle(String key) {
        if (limiter.isBlocked(key, 20)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests", "잠시 뒤에 다시 시도해 주세요.");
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

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "찾을 수 없습니다.");
    }
}
