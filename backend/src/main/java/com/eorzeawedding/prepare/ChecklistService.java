package com.eorzeawedding.prepare;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.prepare.PrepareDtos.ChecklistItemResponse;
import com.eorzeawedding.prepare.PrepareDtos.ChecklistPatch;
import com.eorzeawedding.prepare.PrepareDtos.ChecklistRequest;
import com.eorzeawedding.wedding.Permission;
import com.eorzeawedding.wedding.WeddingAccess;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChecklistService {

    static final int MAX_ITEMS = 100;

    /** '기본 항목 불러오기'로 넣는 준비 항목. 이미 같은 제목이 있으면 건너뛴다. */
    static final List<String> DEFAULTS = List.of(
            "예식 날짜와 시간 정하기",
            "예식 장소(하우징) 정하기",
            "신랑·신부 의상 고르기",
            "청첩장 만들고 공개하기",
            "청첩장 주소 보내기",
            "참석 회신 확인하기",
            "사회·축하 순서 부탁하기",
            "연회 음식과 장식 준비하기",
            "스크린샷 촬영 담당 정하기",
            "예식 전 리허설",
            "예식 후 사진 내려받기");

    private final ChecklistItemRepository items;
    private final WeddingAccess access;

    public ChecklistService(ChecklistItemRepository items, WeddingAccess access) {
        this.items = items;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<ChecklistItemResponse> list(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.READ);
        return items.findAllByWeddingIdOrderByIdAsc(weddingId).stream().map(ChecklistItemResponse::of).toList();
    }

    @Transactional
    public ChecklistItemResponse add(Long userId, Long weddingId, ChecklistRequest req) {
        access.require(userId, weddingId, Permission.WRITE);
        requireRoom(weddingId, 1);
        ChecklistItem item = items.save(new ChecklistItem(weddingId, req.title().trim(), req.dueDate()));
        return ChecklistItemResponse.of(item);
    }

    @Transactional
    public List<ChecklistItemResponse> addDefaults(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.WRITE);
        List<ChecklistItem> existing = items.findAllByWeddingIdOrderByIdAsc(weddingId);
        Set<String> titles = new HashSet<>();
        existing.forEach(i -> titles.add(i.getTitle()));
        List<String> missing = DEFAULTS.stream().filter(t -> !titles.contains(t)).toList();
        requireRoom(weddingId, missing.size());
        missing.forEach(t -> items.save(new ChecklistItem(weddingId, t, null)));
        return items.findAllByWeddingIdOrderByIdAsc(weddingId).stream().map(ChecklistItemResponse::of).toList();
    }

    @Transactional
    public ChecklistItemResponse update(Long userId, Long weddingId, Long itemId, ChecklistPatch patch) {
        access.require(userId, weddingId, Permission.WRITE);
        ChecklistItem item = items.findByIdAndWeddingId(itemId, weddingId).orElseThrow(WeddingAccess::notFound);
        if (patch.title() != null) {
            String title = patch.title().trim();
            if (title.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "validation_failed", "할 일을 입력해 주세요.");
            }
            item.rename(title);
        }
        if (Boolean.TRUE.equals(patch.clearDueDate())) {
            item.setDueDate(null);
        } else if (patch.dueDate() != null) {
            item.setDueDate(patch.dueDate());
        }
        if (patch.done() != null) {
            item.setDone(patch.done(), Instant.now());
        }
        return ChecklistItemResponse.of(item);
    }

    @Transactional
    public void delete(Long userId, Long weddingId, Long itemId) {
        access.require(userId, weddingId, Permission.WRITE);
        ChecklistItem item = items.findByIdAndWeddingId(itemId, weddingId).orElseThrow(WeddingAccess::notFound);
        items.delete(item);
    }

    private void requireRoom(Long weddingId, int adding) {
        if (items.countByWeddingId(weddingId) + adding > MAX_ITEMS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "checklist_full",
                    "할 일은 " + MAX_ITEMS + "개까지 만들 수 있습니다.");
        }
    }
}
