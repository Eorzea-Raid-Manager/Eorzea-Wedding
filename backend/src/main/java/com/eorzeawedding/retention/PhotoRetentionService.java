package com.eorzeawedding.retention;

import com.eorzeawedding.image.ImageService;
import com.eorzeawedding.invitation.InvitationRepository;
import com.eorzeawedding.rsvp.GuestResponseRepository;
import com.eorzeawedding.wedding.Wedding;
import com.eorzeawedding.wedding.WeddingRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 예식 완료 후 180일이 지난 웨딩의 사진과 참석 회신을 지운다. 웨딩 하나씩 따로 처리해 한 곳의 실패가 다른 곳을 막지 않는다. */
@Service
public class PhotoRetentionService {

    private final WeddingRepository weddings;
    private final InvitationRepository invitations;
    private final ImageService images;
    private final GuestResponseRepository responses;

    public PhotoRetentionService(WeddingRepository weddings, InvitationRepository invitations, ImageService images,
                                 GuestResponseRepository responses) {
        this.weddings = weddings;
        this.invitations = invitations;
        this.images = images;
        this.responses = responses;
    }

    @Transactional(readOnly = true)
    public List<Long> expiredWeddingIds(Instant cutoff) {
        return weddings.findExpiredForPhotoPurge(cutoff);
    }

    /**
     * 웨딩의 사진 파일과 기록을 지우고, 청첩장 안의 사진 주소도 비운다.
     * (비우지 않으면 하객 화면에 깨진 사진이 남는다. 사진이 없으면 템플릿 기본 그림이 보인다)
     * 하객이 보낸 참석 회신(게임 내 이름)도 같은 때에 지운다.
     * 웨딩, 청첩장 글, 체크리스트, 방명록은 그대로 둔다.
     */
    @Transactional
    public void purge(Long weddingId, Instant now) {
        Wedding wedding = weddings.findById(weddingId).orElse(null);
        if (wedding == null || !wedding.isCompleted() || wedding.getPhotosPurgedAt() != null) {
            return;
        }
        images.retainOnly(weddingId, Set.of());
        invitations.findByWeddingId(weddingId).ifPresent(inv -> {
            inv.clearPhotos();
            responses.deleteByInvitationId(inv.getId());
        });
        wedding.markPhotosPurged(now);
    }
}
