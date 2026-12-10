package com.eorzeawedding.notify;

import com.eorzeawedding.invitation.Invitation;
import com.eorzeawedding.invitation.InvitationRepository;
import com.eorzeawedding.mail.MailSender;
import com.eorzeawedding.rsvp.GuestResponse;
import com.eorzeawedding.rsvp.GuestResponseRepository;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import com.eorzeawedding.wedding.Wedding;
import com.eorzeawedding.wedding.WeddingRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 최근 24시간에 새 회신을 받은 청첩장의 주인에게 하루 한 번 요약 메일을 보낸다.
 * 하객 이름과 전달 사항은 메일에 담지 않고 건수만 알린다. 이메일 인증을 마쳤고 알림을 켜 둔 주인에게만 보낸다.
 */
@Service
public class ReplyDigestService {

    /** 서비스 이름. 메일 제목에 쓴다. 이름을 바꿀 때는 환경 변수 BRAND_NAME 만 바꾼다. */
    @Value("${app.brand-name:EORZEA WEDDING}")
    private String brand = "EORZEA WEDDING";

    private static final Logger log = LoggerFactory.getLogger(ReplyDigestService.class);

    public record Result(int weddings, int sent) {
    }

    private final GuestResponseRepository responses;
    private final InvitationRepository invitations;
    private final WeddingRepository weddings;
    private final UserRepository users;
    private final MailSender mail;
    private final String siteUrl;

    public ReplyDigestService(GuestResponseRepository responses, InvitationRepository invitations,
                              WeddingRepository weddings, UserRepository users, MailSender mail,
                              @Value("${app.site-url}") String siteUrl) {
        this.responses = responses;
        this.invitations = invitations;
        this.weddings = weddings;
        this.users = users;
        this.mail = mail;
        this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
    }

    @Transactional(readOnly = true)
    public Result send(Instant now) {
        List<GuestResponse> recent = responses.findAllByCreatedAtAfter(now.minus(Duration.ofHours(24)));
        if (recent.isEmpty()) {
            return new Result(0, 0);
        }
        Map<Long, List<GuestResponse>> byInvitation = recent.stream()
                .collect(Collectors.groupingBy(GuestResponse::getInvitationId));
        Map<Long, Invitation> invitationById = invitations.findAllById(byInvitation.keySet()).stream()
                .collect(Collectors.toMap(Invitation::getId, Function.identity()));
        Map<Long, Wedding> weddingById = weddings.findAllById(
                invitationById.values().stream().map(Invitation::getWeddingId).toList()).stream()
                .collect(Collectors.toMap(Wedding::getId, Function.identity()));
        Map<Long, User> ownerById = users.findAllById(
                weddingById.values().stream().map(Wedding::getOwnerId).distinct().toList()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        // 주인 한 명이 청첩장을 여러 개 가졌어도 메일은 한 통만 보낸다.
        Map<Long, StringBuilder> lines = new LinkedHashMap<>();
        Map<Long, Integer> counts = new HashMap<>();
        int weddingCount = 0;
        for (Map.Entry<Long, List<GuestResponse>> e : byInvitation.entrySet()) {
            Invitation invitation = invitationById.get(e.getKey());
            Wedding wedding = invitation == null ? null : weddingById.get(invitation.getWeddingId());
            User owner = wedding == null ? null : ownerById.get(wedding.getOwnerId());
            if (owner == null || !owner.isEmailVerified() || !owner.isReplyNotify() || owner.isSuspended()) {
                continue;
            }
            int attending = 0;
            int declined = 0;
            int undecided = 0;
            for (GuestResponse r : e.getValue()) {
                switch (r.getAttendanceStatus()) {
                    case "attending" -> attending++;
                    case "declined" -> declined++;
                    default -> undecided++;
                }
            }
            lines.computeIfAbsent(owner.getId(), k -> new StringBuilder())
                    .append("· ").append(wedding.getTitle()).append(": 새 회신 ").append(e.getValue().size())
                    .append("건 (참석 ").append(attending).append(", 불참 ").append(declined)
                    .append(", 미정 ").append(undecided).append(")\n  ")
                    .append(siteUrl).append("/weddings/").append(wedding.getId()).append("/responses\n");
            counts.merge(owner.getId(), e.getValue().size(), Integer::sum);
            weddingCount++;
        }

        int sent = 0;
        for (Map.Entry<Long, StringBuilder> e : lines.entrySet()) {
            User owner = ownerById.get(e.getKey());
            String body = "최근 24시간에 청첩장으로 새 회신이 도착했습니다.\n\n" + e.getValue() + "\n"
                    + "하객의 이름과 전달 사항은 메일에 담지 않았습니다. 위 주소에서 확인해 주세요.\n"
                    + "이 메일을 그만 받으려면 계정 화면에서 '새 회신 메일 알림'을 끄세요. ("
                    + siteUrl + "/account)";
            try {
                mail.send(owner.getEmail(), "[" + brand + "] 새 회신 " + counts.get(owner.getId()) + "건", body);
                sent++;
            } catch (RuntimeException ex) {
                log.warn("회신 알림 메일을 보내지 못했습니다. userId={}", owner.getId(), ex);
            }
        }
        log.info("회신 알림: 청첩장={} 발송={}", weddingCount, sent);
        return new Result(weddingCount, sent);
    }
}
