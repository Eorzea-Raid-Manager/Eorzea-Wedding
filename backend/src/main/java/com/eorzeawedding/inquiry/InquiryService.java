package com.eorzeawedding.inquiry;

import com.eorzeawedding.admin.AdminAction;
import com.eorzeawedding.admin.AdminActionRepository;
import com.eorzeawedding.admin.AdminGuard;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.inquiry.InquiryDtos.AdminInquiry;
import com.eorzeawedding.inquiry.InquiryDtos.Created;
import com.eorzeawedding.inquiry.InquiryDtos.CreateRequest;
import com.eorzeawedding.inquiry.InquiryDtos.InquirySummary;
import com.eorzeawedding.inquiry.InquiryDtos.InquiryView;
import com.eorzeawedding.inquiry.InquiryDtos.Message;
import com.eorzeawedding.mail.MailSender;
import com.eorzeawedding.rsvp.RsvpRateLimiter;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import com.eorzeawedding.wedding.WeddingAccess;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 사이트 문의. 로그인 없이도 보낼 수 있고, 답변은 사이트 안(문의 주소)에서 본다.
 * 메일에는 문의 내용이나 답변 내용을 담지 않고 주소만 담는다. 로그에는 번호와 상태만 남긴다.
 */
@Service
public class InquiryService {

    private static final Logger log = LoggerFactory.getLogger(InquiryService.class);
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    /** 문의한 사람이 한 문의에 남길 수 있는 글 수(처음 문의 포함). */
    static final int MAX_USER_MESSAGES = 5;
    /** 처리 완료 뒤 보관 기간. */
    public static final Duration RETENTION = Duration.ofDays(365);

    private static final SecureRandom RANDOM = new SecureRandom();

    /** 서비스 이름. 메일 제목에 쓴다. */
    @Value("${app.brand-name:EORZEA WEDDING}")
    private String brand = "EORZEA WEDDING";

    private final InquiryRepository inquiries;
    private final InquiryMessageRepository messages;
    private final UserRepository users;
    private final AdminGuard guard;
    private final AdminActionRepository actions;
    private final RsvpRateLimiter limiter;
    private final MailSender mail;
    private final String siteUrl;

    public InquiryService(InquiryRepository inquiries, InquiryMessageRepository messages, UserRepository users,
                          AdminGuard guard, AdminActionRepository actions, RsvpRateLimiter limiter, MailSender mail,
                          @Value("${app.site-url}") String siteUrl) {
        this.inquiries = inquiries;
        this.messages = messages;
        this.users = users;
        this.guard = guard;
        this.actions = actions;
        this.limiter = limiter;
        this.mail = mail;
        this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
    }

    // ---- 문의한 사람 ----

    @Transactional
    public Created create(CreateRequest req, Long userId, String clientKey) {
        String email = req.email() == null ? "" : req.email().trim().toLowerCase(Locale.ROOT);
        if (email.isEmpty() && userId != null) {
            email = users.findById(userId).map(User::getEmail).orElse("");
        }
        if (!EMAIL.matcher(email).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_email", "답변을 받을 이메일을 올바르게 적어 주세요.");
        }
        acquire("inquiry|" + clientKey);
        acquire("inquiry-email|" + email);

        Inquiry inquiry = inquiries.save(new Inquiry(userId, email, req.category(), req.subject().trim(), newToken()));
        messages.save(new InquiryMessage(inquiry.getId(), InquiryMessage.USER, req.body().trim()));
        log.info("문의 접수: id={} category={} member={}", inquiry.getId(), inquiry.getCategory(), userId != null);
        sendQuietly(email, "[" + brand + "] 문의가 접수되었습니다",
                "문의가 접수되었습니다. 답변이 등록되면 다시 메일로 알려 드립니다.\n\n"
                        + "문의 내용과 답변은 아래 주소에서 확인할 수 있습니다. 이 주소를 아는 사람은 문의를 볼 수 있으니 다른 사람에게 알리지 마세요.\n"
                        + link(inquiry) + "\n\n"
                        + "처리가 끝난 문의는 1년 뒤에 지워집니다.");
        return new Created(inquiry.getId(), inquiry.getAccessToken());
    }

    @Transactional(readOnly = true)
    public InquiryView viewByToken(String token) {
        return view(byToken(token));
    }

    @Transactional
    public InquiryView replyByToken(String token, String body, String clientKey) {
        Inquiry inquiry = byToken(token);
        acquire("inquiry-reply|" + clientKey);
        return userMessage(inquiry, body);
    }

    @Transactional(readOnly = true)
    public List<InquirySummary> mine(Long userId) {
        return inquiries.findAllByUserIdOrderByIdDesc(userId).stream()
                .map(i -> new InquirySummary(i.getId(), i.getCategory(), i.getSubject(), i.getStatus(),
                        i.getCreatedAt(), i.getUpdatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public InquiryView mineDetail(Long userId, Long id) {
        return view(inquiries.findByIdAndUserId(id, userId).orElseThrow(WeddingAccess::notFound));
    }

    @Transactional
    public InquiryView mineReply(Long userId, Long id, String body) {
        Inquiry inquiry = inquiries.findByIdAndUserId(id, userId).orElseThrow(WeddingAccess::notFound);
        acquire("inquiry-reply|u" + userId);
        return userMessage(inquiry, body);
    }

    private InquiryView userMessage(Inquiry inquiry, String body) {
        if (inquiry.isDone()) {
            throw new ApiException(HttpStatus.CONFLICT, "inquiry_closed",
                    "처리가 끝난 문의입니다. 다른 내용은 새 문의로 보내 주세요.");
        }
        if (messages.countByInquiryIdAndSender(inquiry.getId(), InquiryMessage.USER) >= MAX_USER_MESSAGES) {
            throw new ApiException(HttpStatus.CONFLICT, "inquiry_message_limit",
                    "한 문의에 남길 수 있는 글 수를 넘었습니다. 새 문의로 보내 주세요.");
        }
        messages.save(new InquiryMessage(inquiry.getId(), InquiryMessage.USER, body.trim()));
        // 답변을 받은 뒤 다시 글을 남기면 운영자가 다시 보도록 대기 상태로 되돌린다.
        inquiry.changeStatus(Inquiry.OPEN, Instant.now());
        inquiries.save(inquiry);
        return view(inquiry);
    }

    private InquiryView view(Inquiry inquiry) {
        List<Message> list = messages.findAllByInquiryIdOrderByIdAsc(inquiry.getId()).stream()
                .map(InquiryService::toMessage).toList();
        long userCount = list.stream().filter(m -> InquiryMessage.USER.equals(m.sender())).count();
        boolean canReply = !inquiry.isDone() && userCount < MAX_USER_MESSAGES;
        return new InquiryView(inquiry.getId(), inquiry.getCategory(), inquiry.getSubject(), inquiry.getStatus(),
                inquiry.getCreatedAt(), inquiry.getUpdatedAt(), canReply, list);
    }

    private Inquiry byToken(String token) {
        if (token == null || token.length() > 64) {
            throw WeddingAccess.notFound();
        }
        return inquiries.findByAccessToken(token).orElseThrow(WeddingAccess::notFound);
    }

    // ---- 운영자 ----

    @Transactional(readOnly = true)
    public List<AdminInquiry> adminList(Long adminId, String status) {
        guard.require(adminId);
        List<Inquiry> rows = status == null || status.isBlank()
                ? inquiries.findTop200ByOrderByIdDesc()
                : inquiries.findTop200ByStatusOrderByIdDesc(status);
        Map<Long, List<Message>> byInquiry = rows.isEmpty() ? Map.of()
                : messages.findAllByInquiryIdInOrderByIdAsc(rows.stream().map(Inquiry::getId).toList()).stream()
                        .collect(Collectors.groupingBy(InquiryMessage::getInquiryId,
                                Collectors.mapping(InquiryService::toMessage, Collectors.toList())));
        return rows.stream().map(i -> new AdminInquiry(i.getId(), i.getUserId(), i.getEmail(), i.getCategory(),
                i.getSubject(), i.getStatus(), i.getAdminNote(), i.getCreatedAt(), i.getUpdatedAt(),
                byInquiry.getOrDefault(i.getId(), List.of()))).toList();
    }

    @Transactional
    public void adminReply(Long adminId, Long id, String body) {
        guard.require(adminId);
        Inquiry inquiry = inquiries.findById(id).orElseThrow(WeddingAccess::notFound);
        messages.save(new InquiryMessage(id, InquiryMessage.ADMIN, body.trim()));
        inquiry.changeStatus(Inquiry.ANSWERED, Instant.now());
        inquiries.save(inquiry);
        record(adminId, "inquiry_reply", id, null);
        sendQuietly(inquiry.getEmail(), "[" + brand + "] 문의에 답변이 등록되었습니다",
                "문의에 답변이 등록되었습니다. 아래 주소에서 확인해 주세요.\n" + link(inquiry) + "\n\n"
                        + "답변 내용은 메일에 담지 않았습니다. 이 주소를 아는 사람은 문의를 볼 수 있으니 다른 사람에게 알리지 마세요.");
    }

    @Transactional
    public void adminUpdate(Long adminId, Long id, String status, String note) {
        guard.require(adminId);
        Inquiry inquiry = inquiries.findById(id).orElseThrow(WeddingAccess::notFound);
        if (!status.equals(inquiry.getStatus())) {
            inquiry.changeStatus(status, Instant.now());
        }
        inquiry.setAdminNote(note == null || note.isBlank() ? null : note.trim());
        inquiries.save(inquiry);
        record(adminId, "inquiry_status", id, status);
    }

    // ---- 정리 ----

    /** 처리 완료 뒤 1년이 지난 문의를 지운다. */
    @Transactional
    public int purgeResolved(Instant now) {
        List<Long> ids = inquiries.idsResolvedBefore(now.minus(RETENTION));
        delete(ids);
        log.info("문의 보관 기간 정리: 삭제={}", ids.size());
        return ids.size();
    }

    /** 회원 탈퇴 때 그 회원의 문의를 지운다. */
    @Transactional
    public void deleteAllOf(Long userId) {
        delete(inquiries.idsOfUser(userId));
    }

    @Transactional(readOnly = true)
    public long openCount() {
        return inquiries.countByStatus(Inquiry.OPEN);
    }

    private void delete(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        messages.deleteAllOf(ids);
        inquiries.deleteAllById(ids);
    }

    // ---- 공통 ----

    private void record(Long adminId, String action, Long targetId, String detail) {
        actions.save(new AdminAction(adminId, action, "inquiry", targetId, detail, Instant.now()));
    }

    private void acquire(String key) {
        if (!limiter.tryAcquire(key)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                    "잠시 후에 다시 보내 주세요. 짧은 시간에 너무 많이 보냈습니다.");
        }
    }

    private String link(Inquiry inquiry) {
        return siteUrl + "/contact/" + inquiry.getAccessToken();
    }

    private void sendQuietly(String to, String subject, String text) {
        try {
            mail.send(to, subject, text);
        } catch (RuntimeException e) {
            log.warn("문의 알림 메일을 보내지 못했습니다.", e);
        }
    }

    private static Message toMessage(InquiryMessage m) {
        return new Message(m.getSender(), m.getBody(), m.getCreatedAt());
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
