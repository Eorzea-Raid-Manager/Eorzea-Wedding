package com.eorzeawedding.sheet;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class SheetDtos {

    private SheetDtos() {
    }

    /** 항목 정의. 화면이 양식을 그리는 데 쓴다. */
    public record SchemaResponse(List<SheetSchema.Section> sections, List<SheetSchema.Field> fields) {
    }

    /** 모집글을 저장할 때 받는 값. 임시저장이므로 비어 있어도 된다. */
    public record SheetRequest(Map<String, Object> content, String characterName, String kakaoUrl,
                               Boolean adultConfirmed) {
    }

    public record StatusRequest(String status) {
    }

    public record ApplyRequest(String characterName, String message, Boolean adultConfirmed) {
    }

    public record ReportRequest(String reason, String detail) {
    }

    public record HiddenRequest(boolean hidden) {
    }

    public record ActionRequest(String action) {
    }

    /** 내가 낸 지원서. */
    public record MyApplication(Long id, String status, String message, Instant createdAt) {
    }

    /** 수락된 뒤에만 보이는 정보. */
    public record Reveal(String characterName, String kakaoUrl) {
    }

    /** 조건 일치율. 보는 사람이 쓴 자기 모집글과 견준 결과. */
    public record MatchView(int matched, int total, int percent, List<String> missed, List<String> mustMissed) {
    }

    /**
     * 모집글. 글쓴이 본인에게만 characterName, kakaoUrl, adultConfirmed, applicationCount 가 채워지고,
     * 다른 사람에게는 비어 있다. (수락된 지원자는 reveal 로 받는다)
     */
    public record SheetView(Long id, boolean mine, String status, boolean published, boolean hidden,
                            Map<String, Object> content, Instant createdAt, Instant updatedAt,
                            String characterName, String kakaoUrl, Boolean adultConfirmed,
                            Long applicationCount, MyApplication myApplication, Reveal reveal,
                            MatchView match, List<Long> photos, Map<Long, PhotoFocus> photoFocus,
                            /** 목록에서 순서를 정하는 시각(올린 때 또는 끌어올린 때). */
                            Instant listedAt,
                            /** 글쓴이에게만. 다음에 끌어올릴 수 있는 시각. 지금 올릴 수 있으면 비어 있다. */
                            Instant nextBumpAt) {
    }

    /** 사진을 틀에 맞춰 보여 줄 때의 중심(x, y: 0~100)과 확대(zoom: 100~300). */
    public record PhotoFocus(Integer x, Integer y, Integer zoom) {
    }

    /** 사진 목록 응답. focus 는 사진 번호별 위치. */
    public record PhotoList(List<Long> photos, Map<Long, PhotoFocus> focus) {
    }

    public record SheetPage(List<SheetView> items, int page, int size, long total) {
    }

    /** 모집자가 보는 지원서. 지원자의 캐릭터명은 수락된 뒤에만 채워진다. */
    public record ApplicationView(Long id, String status, String message, String characterName, Instant createdAt,
                                  /** 지원자의 모집글과 견준 일치율. 지원자가 모집글을 쓰지 않았으면 비어 있다. */
                                  MatchView match) {
    }

    /** 차단 목록. 상대가 누구인지는 알려 주지 않는다. */
    public record BlockView(Long id, Instant createdAt) {
    }

    public record SearchRequest(String name, String query) {
    }

    public record SavedSearchView(Long id, String name, String query, Instant createdAt) {
    }

    /** 내가 지원한 글과 결과. */
    public record AppliedView(Long applicationId, String status, String message, Instant createdAt,
                              SheetView sheet) {
    }

    public record AdminHiddenSheet(Long sheetId, Map<String, Object> content, List<Long> photos) {
    }

    public record AdminSheetReport(Long id, Long sheetId, String reason, String detail, Instant createdAt,
                                   boolean sheetHidden, Map<String, Object> content,
                                   List<Long> photos) {
    }
}
