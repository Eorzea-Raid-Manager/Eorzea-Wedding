package com.eorzeawedding.invitation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * 사용자가 채우는 청첩장 텍스트. JSON 으로 invitations.content 에 저장한다.
 * 정해진 항목만 받고, 길이를 제한한다. (title 과 introduction 은 별도 컬럼)
 * 사진은 업로드 API 가 돌려준 주소(/api/images/{key})만 받는다.
 */
public record InvitationContent(
        @Size(max = 50, message = "신랑 이름이 너무 깁니다.") String groomName,
        @Size(max = 50, message = "신부 이름이 너무 깁니다.") String brideName,
        @Size(max = 30, message = "서버 이름이 너무 깁니다.") String world,
        @Size(max = 40, message = "예식 일시 형식이 올바르지 않습니다.") String ceremonyAt,
        @Size(max = 200, message = "장소가 너무 깁니다.") String place,
        @Size(max = 200, message = "만남의 장소가 너무 깁니다.") String meetingPlace,
        @Size(max = 1000, message = "찾아오는 방법이 너무 깁니다.") String directions,
        @Size(max = 1000, message = "초대 문구가 너무 깁니다.") String message,
        @Pattern(regexp = IMAGE_URL, message = "사진 주소가 올바르지 않습니다.") String coverImage,
        @Size(max = 20, message = "사진은 20장까지 넣을 수 있습니다.")
        List<@Pattern(regexp = IMAGE_URL, message = "사진 주소가 올바르지 않습니다.") String> photos,
        @Size(max = 21, message = "사진 위치 정보가 너무 많습니다.")
        Map<@Pattern(regexp = IMAGE_URL, message = "사진 주소가 올바르지 않습니다.") String, @Valid Focus> focus) {

    /** 사진이 틀에 맞춰 잘릴 때 보여 줄 중심점(%, 0~100)과 확대 비율(%, 100~300, 없으면 100). */
    public record Focus(
            @NotNull @Min(0) @Max(100) Integer x,
            @NotNull @Min(0) @Max(100) Integer y,
            @Min(100) @Max(300) Integer zoom) {
    }

    public static final String IMAGE_URL =
            "^/api/images/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$";

    /** 사진 주소만 비운 사본. 보관 기간이 지나 사진을 지울 때 쓴다. */
    public InvitationContent withoutPhotos() {
        return new InvitationContent(groomName, brideName, world, ceremonyAt, place, meetingPlace, directions,
                message, null, List.of(), Map.of());
    }

    public static InvitationContent empty() {
        return new InvitationContent(null, null, null, null, null, null, null, null, null, List.of(), Map.of());
    }
}
