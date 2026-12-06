package com.eorzeawedding.auth;

import org.springframework.security.oauth2.jwt.Jwt;

public final class Principals {

    private Principals() {
    }

    /** 액세스 토큰(JWT)의 subject 에서 사용자 id 를 꺼낸다. */
    public static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
