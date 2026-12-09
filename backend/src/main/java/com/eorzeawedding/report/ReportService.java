package com.eorzeawedding.report;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.guestbook.GuestbookEntry;
import com.eorzeawedding.guestbook.GuestbookEntryRepository;
import com.eorzeawedding.invitation.Invitation;
import com.eorzeawedding.invitation.InvitationRepository;
import com.eorzeawedding.report.ReportDtos.ReportRequest;
import com.eorzeawedding.rsvp.RsvpRateLimiter;
import com.eorzeawedding.wedding.WeddingAccess;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 하객의 신고 접수. 로그인이 필요 없고, 같은 사람이 짧은 시간에 반복하지 못하게 한다. */
@Service
public class ReportService {

    private final ReportRepository reports;
    private final InvitationRepository invitations;
    private final GuestbookEntryRepository entries;
    private final RsvpRateLimiter limiter;

    public ReportService(ReportRepository reports, InvitationRepository invitations,
                         GuestbookEntryRepository entries, RsvpRateLimiter limiter) {
        this.reports = reports;
        this.invitations = invitations;
        this.entries = entries;
        this.limiter = limiter;
    }

    @Transactional
    public void reportInvitation(String slug, ReportRequest req, String clientKey) {
        Invitation invitation = publicInvitation(slug);
        acquire(clientKey, slug);
        reports.save(new Report(invitation.getWeddingId(), Report.INVITATION, null, req.reason(),
                blankToNull(req.detail())));
    }

    @Transactional
    public void reportGuestbookEntry(String slug, Long entryId, ReportRequest req, String clientKey) {
        Invitation invitation = publicInvitation(slug);
        GuestbookEntry entry = entries.findByIdAndWeddingId(entryId, invitation.getWeddingId())
                .filter(e -> GuestbookEntry.VISIBLE.equals(e.getVisibility()))
                .orElseThrow(WeddingAccess::notFound);
        acquire(clientKey, slug);
        reports.save(new Report(invitation.getWeddingId(), Report.GUESTBOOK, entry.getId(), req.reason(),
                blankToNull(req.detail())));
    }

    private Invitation publicInvitation(String slug) {
        Invitation invitation = invitations.findBySlug(slug).orElseThrow(WeddingAccess::notFound);
        if (invitation.isPrivate()) {
            throw WeddingAccess.notFound();
        }
        return invitation;
    }

    private void acquire(String clientKey, String slug) {
        if (!limiter.tryAcquire("report|" + clientKey + "|" + slug)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                    "잠시 후에 다시 신고해 주세요. 짧은 시간에 너무 많이 보냈습니다.");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
