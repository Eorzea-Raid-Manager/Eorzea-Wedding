package com.eorzeawedding.prepare;

import com.eorzeawedding.guestbook.GuestbookEntryRepository;
import com.eorzeawedding.invitation.InvitationRepository;
import com.eorzeawedding.rsvp.GuestResponse;
import com.eorzeawedding.rsvp.GuestResponseRepository;
import com.eorzeawedding.wedding.Permission;
import com.eorzeawedding.wedding.Wedding;
import com.eorzeawedding.wedding.WeddingAccess;
import com.eorzeawedding.wedding.WeddingRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 청첩장 주인용 요약. 이미 저장된 회신, 체크리스트, 방명록만 세고 방문 수 같은 새 정보는 모으지 않는다. */
@Service
public class DashboardService {

    public record Dashboard(Instant ceremonyDate, String status, long replies, long attending, long declined,
                            long undecided, long checklistTotal, long checklistDone, long guestbook) {
    }

    private final WeddingAccess access;
    private final WeddingRepository weddings;
    private final InvitationRepository invitations;
    private final GuestResponseRepository responses;
    private final ChecklistItemRepository checklist;
    private final GuestbookEntryRepository guestbook;

    public DashboardService(WeddingAccess access, WeddingRepository weddings, InvitationRepository invitations,
                            GuestResponseRepository responses, ChecklistItemRepository checklist,
                            GuestbookEntryRepository guestbook) {
        this.access = access;
        this.weddings = weddings;
        this.invitations = invitations;
        this.responses = responses;
        this.checklist = checklist;
        this.guestbook = guestbook;
    }

    @Transactional(readOnly = true)
    public Dashboard get(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.READ);
        Wedding wedding = weddings.findById(weddingId).orElseThrow(WeddingAccess::notFound);
        long attending = 0;
        long declined = 0;
        long undecided = 0;
        var invitation = invitations.findByWeddingId(weddingId);
        if (invitation.isPresent()) {
            List<GuestResponse> list = responses.findAllByInvitationIdOrderByIdDesc(invitation.get().getId());
            for (GuestResponse r : list) {
                switch (r.getAttendanceStatus()) {
                    case "attending" -> attending++;
                    case "declined" -> declined++;
                    default -> undecided++;
                }
            }
        }
        List<ChecklistItem> items = checklist.findAllByWeddingIdOrderByIdAsc(weddingId);
        long done = items.stream().filter(i -> i.getDoneAt() != null).count();
        return new Dashboard(wedding.getCeremonyDate(), wedding.getStatus(), attending + declined + undecided,
                attending, declined, undecided, items.size(), done, guestbook.countByWeddingId(weddingId));
    }
}
