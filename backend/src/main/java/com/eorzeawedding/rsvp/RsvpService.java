package com.eorzeawedding.rsvp;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.common.ProfanityFilter;
import com.eorzeawedding.invitation.Invitation;
import com.eorzeawedding.invitation.InvitationRepository;
import com.eorzeawedding.rsvp.RsvpDtos.RsvpItem;
import com.eorzeawedding.rsvp.RsvpDtos.RsvpList;
import com.eorzeawedding.rsvp.RsvpDtos.RsvpRequest;
import com.eorzeawedding.rsvp.RsvpDtos.RsvpSummary;
import com.eorzeawedding.wedding.Permission;
import com.eorzeawedding.wedding.WeddingAccess;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RsvpService {

    static final int MAX_PER_INVITATION = 500;
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.of("Asia/Seoul"));

    private final GuestResponseRepository responses;
    private final InvitationRepository invitations;
    private final WeddingAccess access;
    private final RsvpRateLimiter limiter;
    private final ProfanityFilter profanity;

    public RsvpService(GuestResponseRepository responses, InvitationRepository invitations,
                       WeddingAccess access, RsvpRateLimiter limiter, ProfanityFilter profanity) {
        this.profanity = profanity;
        this.responses = responses;
        this.invitations = invitations;
        this.access = access;
        this.limiter = limiter;
    }

    /** 하객이 회신을 보낸다. 공개 중인 청첩장에만 보낼 수 있다. */
    @Transactional
    public void submit(String slug, RsvpRequest req, String clientKey) {
        Invitation invitation = invitations.findBySlug(slug).orElseThrow(WeddingAccess::notFound);
        if (invitation.isPrivate()) {
            throw WeddingAccess.notFound();
        }
        profanity.require(req.guestName(), req.message());
        if (!limiter.tryAcquire(clientKey + "|" + slug)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                    "잠시 후에 다시 보내 주세요. 짧은 시간에 너무 많이 보냈습니다.");
        }
        if (responses.countByInvitationId(invitation.getId()) >= MAX_PER_INVITATION) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "rsvp_full", "더 이상 회신을 받을 수 없습니다.");
        }
        boolean attending = "attending".equals(req.attendanceStatus());
        int companions = attending && req.companionCount() != null ? req.companionCount() : 0;
        responses.save(new GuestResponse(invitation.getId(), req.guestName().trim(), blankToNull(req.world()),
                req.attendanceStatus(), companions, blankToNull(req.message())));
    }

    @Transactional(readOnly = true)
    public RsvpList list(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.READ);
        List<GuestResponse> all = invitationOf(weddingId)
                .map(i -> responses.findAllByInvitationIdOrderByIdDesc(i.getId())).orElse(List.of());
        return new RsvpList(summarize(all), all.stream().map(RsvpItem::of).toList());
    }

    @Transactional
    public void delete(Long userId, Long weddingId, Long responseId) {
        access.require(userId, weddingId, Permission.WRITE);
        Invitation invitation = invitationOf(weddingId).orElseThrow(WeddingAccess::notFound);
        GuestResponse response = responses.findByIdAndInvitationId(responseId, invitation.getId())
                .orElseThrow(WeddingAccess::notFound);
        responses.delete(response);
    }

    @Transactional(readOnly = true)
    public String csv(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.READ);
        List<GuestResponse> all = invitationOf(weddingId)
                .map(i -> responses.findAllByInvitationIdOrderByIdDesc(i.getId())).orElse(List.of());
        StringBuilder sb = new StringBuilder("﻿캐릭터명,서버,참석,동행 인원,전달 사항,접수 시각\r\n");
        for (GuestResponse r : all) {
            sb.append(cell(r.getGuestName())).append(',')
                    .append(cell(r.getWorld())).append(',')
                    .append(cell(statusLabel(r.getAttendanceStatus()))).append(',')
                    .append(r.getCompanionCount()).append(',')
                    .append(cell(r.getMessage())).append(',')
                    .append(cell(r.getCreatedAt() == null ? "" : TIME.format(r.getCreatedAt())))
                    .append("\r\n");
        }
        return sb.toString();
    }

    private java.util.Optional<Invitation> invitationOf(Long weddingId) {
        return invitations.findByWeddingId(weddingId);
    }

    static RsvpSummary summarize(List<GuestResponse> all) {
        int attending = 0;
        int headcount = 0;
        int declined = 0;
        int undecided = 0;
        for (GuestResponse r : all) {
            switch (r.getAttendanceStatus()) {
                case "attending" -> {
                    attending++;
                    headcount += 1 + r.getCompanionCount();
                }
                case "declined" -> declined++;
                default -> undecided++;
            }
        }
        return new RsvpSummary(attending, headcount, declined, undecided);
    }

    private static String statusLabel(String status) {
        return switch (status) {
            case "attending" -> "참석";
            case "declined" -> "불참";
            default -> "미정";
        };
    }

    /** CSV 한 칸. 엑셀이 수식으로 읽지 않도록 위험한 첫 글자 앞에 작은따옴표를 붙인다. */
    static String cell(String value) {
        if (value == null) {
            return "";
        }
        String v = value.replace("\r", " ").replace("\n", " ");
        if (!v.isEmpty() && "=+-@\t".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
