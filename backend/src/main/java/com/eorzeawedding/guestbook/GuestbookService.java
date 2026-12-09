package com.eorzeawedding.guestbook;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.common.ProfanityFilter;
import com.eorzeawedding.guestbook.GuestbookDtos.GuestbookRequest;
import com.eorzeawedding.guestbook.GuestbookDtos.OwnerEntry;
import com.eorzeawedding.guestbook.GuestbookDtos.PublicEntry;
import com.eorzeawedding.invitation.Invitation;
import com.eorzeawedding.invitation.InvitationRepository;
import com.eorzeawedding.report.ReportRepository;
import com.eorzeawedding.rsvp.RsvpRateLimiter;
import com.eorzeawedding.wedding.Permission;
import com.eorzeawedding.wedding.WeddingAccess;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GuestbookService {

    static final int MAX_PER_WEDDING = 300;

    private final GuestbookEntryRepository entries;
    private final InvitationRepository invitations;
    private final WeddingAccess access;
    private final RsvpRateLimiter limiter;
    private final ReportRepository reports;
    private final ProfanityFilter profanity;

    public GuestbookService(GuestbookEntryRepository entries, InvitationRepository invitations,
                            WeddingAccess access, RsvpRateLimiter limiter, ReportRepository reports,
                            ProfanityFilter profanity) {
        this.reports = reports;
        this.profanity = profanity;
        this.entries = entries;
        this.invitations = invitations;
        this.access = access;
        this.limiter = limiter;
    }

    /** 하객이 방명록을 남긴다. 공개 중인 청첩장에만 남길 수 있다. */
    @Transactional
    public void submit(String slug, GuestbookRequest req, String clientKey) {
        Invitation invitation = publicInvitation(slug);
        profanity.require(req.authorName(), req.content());
        if (!limiter.tryAcquire("guestbook|" + clientKey + "|" + slug)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                    "잠시 후에 다시 남겨 주세요. 짧은 시간에 너무 많이 남겼습니다.");
        }
        if (entries.countByWeddingId(invitation.getWeddingId()) >= MAX_PER_WEDDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "guestbook_full", "더 이상 방명록을 받을 수 없습니다.");
        }
        entries.save(new GuestbookEntry(invitation.getWeddingId(), req.authorName().trim(),
                blankToNull(req.world()), req.content().trim()));
    }

    /** 하객이 보는 방명록. 숨긴 글은 빼고 최근 50개만 준다. */
    @Transactional(readOnly = true)
    public List<PublicEntry> listPublic(String slug) {
        Invitation invitation = publicInvitation(slug);
        return entries.findTop50ByWeddingIdAndVisibilityOrderByIdDesc(
                invitation.getWeddingId(), GuestbookEntry.VISIBLE).stream().map(PublicEntry::of).toList();
    }

    @Transactional(readOnly = true)
    public List<OwnerEntry> listForOwner(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.READ);
        Map<Long, Integer> counts = new HashMap<>();
        for (Object[] row : reports.openGuestbookCounts(weddingId)) {
            counts.put((Long) row[0], ((Number) row[1]).intValue());
        }
        return entries.findAllByWeddingIdOrderByIdDesc(weddingId).stream()
                .map(e -> OwnerEntry.of(e, counts.getOrDefault(e.getId(), 0))).toList();
    }

    @Transactional
    public OwnerEntry setVisibility(Long userId, Long weddingId, Long entryId, String visibility) {
        access.require(userId, weddingId, Permission.WRITE);
        GuestbookEntry entry = entries.findByIdAndWeddingId(entryId, weddingId)
                .orElseThrow(WeddingAccess::notFound);
        entry.setVisibility(visibility);
        if (GuestbookEntry.HIDDEN.equals(visibility)) {
            // 숨긴 글에 대한 신고는 끝난 것으로 본다.
            reports.resolveGuestbookReports(weddingId, entryId, Instant.now());
        }
        return OwnerEntry.of(entry, 0);
    }

    @Transactional
    public void delete(Long userId, Long weddingId, Long entryId) {
        access.require(userId, weddingId, Permission.WRITE);
        GuestbookEntry entry = entries.findByIdAndWeddingId(entryId, weddingId)
                .orElseThrow(WeddingAccess::notFound);
        entries.delete(entry);
        reports.resolveGuestbookReports(weddingId, entryId, Instant.now());
    }

    private Invitation publicInvitation(String slug) {
        Invitation invitation = invitations.findBySlug(slug).orElseThrow(WeddingAccess::notFound);
        if (invitation.isPrivate()) {
            throw WeddingAccess.notFound();
        }
        return invitation;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
