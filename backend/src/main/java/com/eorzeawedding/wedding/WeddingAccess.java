package com.eorzeawedding.wedding;

import com.eorzeawedding.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** 웨딩에 대한 접근 권한 검사. 멤버가 아니면 존재 여부도 알리지 않도록 404 를 돌려준다. */
@Component
public class WeddingAccess {

    private final WeddingMemberRepository members;

    public WeddingAccess(WeddingMemberRepository members) {
        this.members = members;
    }

    public WeddingMember require(Long userId, Long weddingId, Permission required) {
        WeddingMember member = members.findByWeddingIdAndUserId(weddingId, userId)
                .orElseThrow(WeddingAccess::notFound);
        if (!member.getPermission().allows(required)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "이 작업을 할 권한이 없습니다.");
        }
        return member;
    }

    public static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "찾을 수 없습니다.");
    }
}
