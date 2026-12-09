package com.eorzeawedding.admin;

import com.eorzeawedding.admin.AdminDtos.AdminInvitation;
import com.eorzeawedding.admin.AdminDtos.AdminLog;
import com.eorzeawedding.admin.AdminDtos.AdminUser;
import com.eorzeawedding.admin.AdminDtos.Overview;
import com.eorzeawedding.admin.AdminDtos.PageOf;
import com.eorzeawedding.auth.RefreshTokenRepository;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.guestbook.GuestbookEntry;
import com.eorzeawedding.guestbook.GuestbookEntryRepository;
import com.eorzeawedding.invitation.Invitation;
import com.eorzeawedding.invitation.InvitationRepository;
import com.eorzeawedding.report.Report;
import com.eorzeawedding.report.ReportDtos.AdminReport;
import com.eorzeawedding.oauth.UserIdentity;
import com.eorzeawedding.oauth.UserIdentityRepository;
import com.eorzeawedding.report.ReportRepository;
import com.eorzeawedding.user.AccountService;
import com.eorzeawedding.user.EmailBanService;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import com.eorzeawedding.wedding.Wedding;
import com.eorzeawedding.wedding.WeddingAccess;
import com.eorzeawedding.wedding.WeddingRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 운영자 화면의 기능: 현황, 신고, 회원, 청첩장. 모든 조치는 로그와 운영 기록(admin_actions)에 남긴다. */
@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);

    private final AdminGuard guard;
    private final ReportRepository reports;
    private final InvitationRepository invitations;
    private final GuestbookEntryRepository entries;
    private final UserRepository users;
    private final WeddingRepository weddings;
    private final UserIdentityRepository identities;
    private final RefreshTokenRepository refreshTokens;
    private final AccountService accounts;
    private final AdminActionRepository actions;
    private final EmailBanService emailBan;

    public AdminService(AdminGuard guard, ReportRepository reports, InvitationRepository invitations,
                        GuestbookEntryRepository entries, UserRepository users, WeddingRepository weddings,
                        UserIdentityRepository identities, RefreshTokenRepository refreshTokens,
                        AccountService accounts, AdminActionRepository actions, EmailBanService emailBan) {
        this.guard = guard;
        this.reports = reports;
        this.invitations = invitations;
        this.entries = entries;
        this.users = users;
        this.weddings = weddings;
        this.identities = identities;
        this.refreshTokens = refreshTokens;
        this.accounts = accounts;
        this.actions = actions;
        this.emailBan = emailBan;
    }

    private static final int PAGE_SIZE = 30;

    @Transactional(readOnly = true)
    public Overview overview(Long adminId) {
        guard.require(adminId);
        long total = invitations.count();
        long publicCount = invitations.countByVisibilityNot(Invitation.PRIVATE);
        return new Overview(users.count(), users.countByCreatedAtAfter(Instant.now().minus(Duration.ofDays(7))),
                users.countBySuspendedAtIsNotNull(), total, publicCount, invitations.countByBlockedAtIsNotNull(),
                reports.countByStatus(Report.OPEN),
                reports.countByStatusAndCreatedAtAfter(Report.OPEN, Instant.now().minus(Duration.ofHours(24))));
    }

    @Transactional(readOnly = true)
    public PageOf<AdminUser> searchUsers(Long adminId, String q, int page) {
        guard.require(adminId);
        Page<User> result = users.search(likeKey(q), PageRequest.of(Math.max(page, 0), PAGE_SIZE));
        Set<Long> ids = result.getContent().stream().map(User::getId).collect(Collectors.toSet());
        Set<Long> google = ids.isEmpty() ? Set.of()
                : new HashSet<>(identities.userIdsWithProvider(UserIdentity.GOOGLE, ids));
        List<AdminUser> items = result.getContent().stream()
                .map(u -> new AdminUser(u.getId(), u.getEmail(), u.getNickname(), u.getWorld(), u.getCreatedAt(),
                        u.isEmailVerified(), google.contains(u.getId()), u.hasPassword(), u.isSuspended(),
                        u.getSuspendedAt(), u.getSuspendReason(), weddings.countByOwnerId(u.getId()),
                        guard.isAdminEmail(u.getEmail())))
                .toList();
        return new PageOf<>(items, result.getNumber(), result.hasNext());
    }

    /** 이용 정지: 로그인과 새 로그인 발급을 막고, 공개 중인 청첩장을 모두 비공개로 돌린다. */
    @Transactional
    public void suspendUser(Long adminId, Long userId, String reason) {
        guard.require(adminId);
        target(adminId, userId);
        Instant now = Instant.now();
        // 일괄 갱신이 영속성 컨텍스트를 비우므로, 다른 변경보다 먼저 하고 회원은 다시 읽는다.
        refreshTokens.revokeAllForUser(userId, now);
        User user = users.findById(userId).orElseThrow(WeddingAccess::notFound);
        user.suspend(reason.trim(), now);
        for (Wedding wedding : weddings.findAllByOwnerId(userId)) {
            invitations.findByWeddingId(wedding.getId()).ifPresent(Invitation::unpublish);
        }
        record(adminId, "suspend_user", "user", userId, reason.trim());
    }

    /** 정지를 풀어도 비공개로 돌린 청첩장은 주인이 다시 공개해야 한다. */
    @Transactional
    public void unsuspendUser(Long adminId, Long userId) {
        guard.require(adminId);
        target(adminId, userId).unsuspend();
        record(adminId, "unsuspend_user", "user", userId, null);
    }

    /**
     * 강제 탈퇴: 본인 탈퇴와 같은 삭제를 한다. 함께 편집 중인 웨딩이 있으면 막히므로 그때는 정지를 쓴다.
     * 같은 이메일로 다시 가입하지 못하도록 이메일의 해시를 남긴다. (원문은 남기지 않는다)
     */
    @Transactional
    public void deleteUser(Long adminId, Long userId, String reason) {
        guard.require(adminId);
        String email = target(adminId, userId).getEmail();
        accounts.deleteAccount(userId);
        emailBan.ban(email);
        record(adminId, "delete_user", "user", userId, reason.trim());
    }

    /** 잘못 막은 이메일의 재가입 차단을 푼다. 기록에는 이메일 없이 사유만 남긴다. */
    @Transactional
    public void releaseEmailBan(Long adminId, String email, String reason) {
        guard.require(adminId);
        if (!emailBan.release(email)) {
            throw WeddingAccess.notFound();
        }
        record(adminId, "release_email_ban", "email", null, reason.trim());
    }

    @Transactional(readOnly = true)
    public PageOf<AdminInvitation> searchInvitations(Long adminId, String q, int page) {
        guard.require(adminId);
        Page<Invitation> result = invitations.search(likeKey(q), PageRequest.of(Math.max(page, 0), PAGE_SIZE));
        Map<Long, Wedding> weddingById = weddings.findAllById(
                result.getContent().stream().map(Invitation::getWeddingId).toList()).stream()
                .collect(Collectors.toMap(Wedding::getId, Function.identity()));
        Map<Long, User> ownerById = users.findAllById(
                weddingById.values().stream().map(Wedding::getOwnerId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        List<AdminInvitation> items = result.getContent().stream().map(i -> {
            Wedding w = weddingById.get(i.getWeddingId());
            User owner = w == null ? null : ownerById.get(w.getOwnerId());
            return new AdminInvitation(i.getWeddingId(), i.getSlug(), i.getTitle(), i.getVisibility(), i.isBlocked(),
                    i.getPublishedAt(), owner == null ? null : owner.getId(),
                    owner == null ? null : owner.getNickname(), entries.countByWeddingId(i.getWeddingId()));
        }).toList();
        return new PageOf<>(items, result.getNumber(), result.hasNext());
    }

    /** 신고와 상관없이 청첩장을 차단하거나 해제한다. */
    @Transactional
    public void setInvitationBlocked(Long adminId, Long weddingId, boolean blocked, String reason) {
        guard.require(adminId);
        Invitation invitation = invitations.findByWeddingId(weddingId).orElseThrow(WeddingAccess::notFound);
        if (blocked) {
            invitation.block(Instant.now());
        } else {
            invitation.unblock();
        }
        record(adminId, blocked ? "block_invitation" : "unblock_invitation", "wedding", weddingId, reason);
    }

    @Transactional(readOnly = true)
    public List<AdminLog> recentActions(Long adminId) {
        guard.require(adminId);
        return actions.findTop100ByOrderByIdDesc().stream()
                .map(a -> new AdminLog(a.getId(), a.getAdminUserId(), a.getAction(), a.getTargetType(),
                        a.getTargetId(), a.getDetail(), a.getCreatedAt()))
                .toList();
    }

    /** 운영자 본인과 다른 운영자 계정은 이 화면에서 처리하지 못한다. */
    private User target(Long adminId, Long userId) {
        User user = users.findById(userId).orElseThrow(WeddingAccess::notFound);
        if (user.getId().equals(adminId) || guard.isAdminEmail(user.getEmail())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "운영자 계정은 처리할 수 없습니다.");
        }
        return user;
    }

    private void record(Long adminId, String action, String targetType, Long targetId, String detail) {
        String clipped = detail == null ? null : detail.substring(0, Math.min(detail.length(), 300));
        actions.save(new AdminAction(adminId, action, targetType, targetId, clipped, Instant.now()));
        log.info("운영자 조치: adminId={} action={} {}={}", adminId, action, targetType, targetId);
    }

    /** LIKE 검색어: 소문자로 바꾸고, 사용자가 넣은 와일드카드는 글자로 취급한다. */
    private static String likeKey(String q) {
        if (q == null) {
            return "";
        }
        String s = q.trim().toLowerCase(Locale.ROOT);
        s = s.substring(0, Math.min(s.length(), 50));
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    @Transactional(readOnly = true)
    public List<AdminReport> openReports(Long adminId) {
        guard.require(adminId);
        return reports.findTop200ByStatusOrderByIdDesc(Report.OPEN).stream().map(this::toView).toList();
    }

    @Transactional
    public void act(Long adminId, Long reportId, String action) {
        guard.require(adminId);
        Report report = reports.findById(reportId).orElseThrow(WeddingAccess::notFound);
        Instant now = Instant.now();
        switch (action) {
            case "dismiss" -> {
            }
            case "hide_entry", "delete_entry" -> {
                GuestbookEntry entry = guestbookEntryOf(report);
                if (entry != null) {
                    if ("hide_entry".equals(action)) {
                        entry.setVisibility(GuestbookEntry.HIDDEN);
                    } else {
                        entries.delete(entry);
                    }
                }
                // 같은 글에 대한 다른 신고도 함께 끝낸다. (일괄 갱신 뒤에는 이 신고를 다시 읽는다)
                reports.resolveGuestbookReports(report.getWeddingId(), report.getTargetId(), now);
                report = reports.findById(reportId).orElseThrow(WeddingAccess::notFound);
            }
            case "block_invitation" -> invitationOf(report).block(now);
            case "unblock_invitation" -> invitationOf(report).unblock();
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "처리 방법이 올바르지 않습니다.");
        }
        report.resolve(now);
        record(adminId, "report_" + action, "report", reportId, "웨딩 #" + report.getWeddingId());
    }

    private GuestbookEntry guestbookEntryOf(Report report) {
        if (!Report.GUESTBOOK.equals(report.getKind()) || report.getTargetId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "방명록 신고에만 쓸 수 있는 처리입니다.");
        }
        return entries.findByIdAndWeddingId(report.getTargetId(), report.getWeddingId()).orElse(null);
    }

    private Invitation invitationOf(Report report) {
        return invitations.findByWeddingId(report.getWeddingId()).orElseThrow(WeddingAccess::notFound);
    }

    private AdminReport toView(Report r) {
        Invitation inv = invitations.findByWeddingId(r.getWeddingId()).orElse(null);
        AdminReport.Entry entry = null;
        if (Report.GUESTBOOK.equals(r.getKind()) && r.getTargetId() != null) {
            entry = entries.findByIdAndWeddingId(r.getTargetId(), r.getWeddingId())
                    .map(e -> new AdminReport.Entry(e.getId(), e.getAuthorName(), e.getWorld(), e.getContent(),
                            e.getVisibility()))
                    .orElse(null);
        }
        return new AdminReport(r.getId(), r.getKind(), r.getReason(), r.getDetail(), r.getCreatedAt(),
                r.getWeddingId(), inv == null ? null : inv.getSlug(), inv == null ? null : inv.getTitle(),
                inv == null ? null : inv.getVisibility(), inv != null && inv.isBlocked(), entry);
    }
}
