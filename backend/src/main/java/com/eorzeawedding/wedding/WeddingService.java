package com.eorzeawedding.wedding;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.image.ImageService;
import com.eorzeawedding.wedding.WeddingDtos.WeddingRequest;
import com.eorzeawedding.wedding.WeddingDtos.WeddingResponse;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WeddingService {

    /** 한 사용자가 만들 수 있는 웨딩 수. 남용을 막기 위한 초기값이다. */
    static final int MAX_OWNED_WEDDINGS = 5;

    private final WeddingRepository weddings;
    private final WeddingMemberRepository members;
    private final WeddingAccess access;
    private final ImageService images;

    public WeddingService(WeddingRepository weddings, WeddingMemberRepository members, WeddingAccess access,
                          ImageService images) {
        this.weddings = weddings;
        this.members = members;
        this.access = access;
        this.images = images;
    }

    @Transactional
    public WeddingResponse create(Long userId, WeddingRequest req) {
        if (weddings.countByOwnerId(userId) >= MAX_OWNED_WEDDINGS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "wedding_limit",
                    "웨딩은 최대 " + MAX_OWNED_WEDDINGS + "개까지 만들 수 있습니다.");
        }
        Wedding wedding = new Wedding(userId, req.title().trim());
        apply(wedding, req);
        weddings.save(wedding);
        WeddingMember owner = members.save(
                new WeddingMember(wedding.getId(), userId, WeddingMember.OWNER, Permission.MANAGE));
        return WeddingResponse.of(wedding, owner);
    }

    @Transactional(readOnly = true)
    public List<WeddingResponse> list(Long userId) {
        return weddings.findAllByMember(userId).stream()
                .map(w -> WeddingResponse.of(w, members.findByWeddingIdAndUserId(w.getId(), userId).orElseThrow()))
                .toList();
    }

    @Transactional(readOnly = true)
    public WeddingResponse get(Long userId, Long weddingId) {
        WeddingMember me = access.require(userId, weddingId, Permission.READ);
        return WeddingResponse.of(load(weddingId), me);
    }

    @Transactional
    public WeddingResponse update(Long userId, Long weddingId, WeddingRequest req) {
        WeddingMember me = access.require(userId, weddingId, Permission.WRITE);
        Wedding wedding = load(weddingId);
        apply(wedding, req);
        return WeddingResponse.of(wedding, me);
    }

    /** 예식 완료 처리. 이 시점부터 사진 보관 기간(180일)이 계산된다. */
    @Transactional
    public WeddingResponse complete(Long userId, Long weddingId) {
        WeddingMember me = access.require(userId, weddingId, Permission.MANAGE);
        Wedding wedding = load(weddingId);
        if (!wedding.isCompleted()) {
            wedding.complete(Instant.now());
        }
        return WeddingResponse.of(wedding, me);
    }

    /** 실수로 완료 처리한 경우를 위한 되돌리기. */
    @Transactional
    public WeddingResponse reopen(Long userId, Long weddingId) {
        WeddingMember me = access.require(userId, weddingId, Permission.MANAGE);
        Wedding wedding = load(weddingId);
        wedding.reopen();
        return WeddingResponse.of(wedding, me);
    }

    /** 삭제는 만든 사람(owner)만 할 수 있다. 청첩장과 멤버는 DB 에서 함께 지워진다. */
    @Transactional
    public void delete(Long userId, Long weddingId) {
        WeddingMember me = access.require(userId, weddingId, Permission.MANAGE);
        if (!me.isOwner()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "웨딩을 만든 사람만 삭제할 수 있습니다.");
        }
        images.retainOnly(weddingId, Set.of());
        weddings.delete(load(weddingId));
    }

    private Wedding load(Long weddingId) {
        return weddings.findById(weddingId).orElseThrow(WeddingAccess::notFound);
    }

    private static void apply(Wedding wedding, WeddingRequest req) {
        wedding.edit(req.title().trim(), blankToNull(req.groomCharacter()), blankToNull(req.brideCharacter()),
                blankToNull(req.world()), req.ceremonyDate(), blankToNull(req.ceremonyLocation()));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
