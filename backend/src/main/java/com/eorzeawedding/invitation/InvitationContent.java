package com.eorzeawedding.invitation;

import jakarta.validation.constraints.Size;

/**
 * 사용자가 채우는 청첩장 텍스트. JSON 으로 invitations.content 에 저장한다.
 * 정해진 항목만 받고, 길이를 제한한다. (title 과 introduction 은 별도 컬럼)
 * 사진은 사진 업로드 기능과 함께 추가한다.
 */
public record InvitationContent(
        @Size(max = 50, message = "신랑 이름이 너무 깁니다.") String groomName,
        @Size(max = 50, message = "신부 이름이 너무 깁니다.") String brideName,
        @Size(max = 30, message = "서버 이름이 너무 깁니다.") String world,
        @Size(max = 40, message = "예식 일시 형식이 올바르지 않습니다.") String ceremonyAt,
        @Size(max = 200, message = "장소가 너무 깁니다.") String place,
        @Size(max = 200, message = "만남의 장소가 너무 깁니다.") String meetingPlace,
        @Size(max = 1000, message = "찾아오는 방법이 너무 깁니다.") String directions,
        @Size(max = 1000, message = "초대 문구가 너무 깁니다.") String message) {

    public static InvitationContent empty() {
        return new InvitationContent(null, null, null, null, null, null, null, null);
    }
}
