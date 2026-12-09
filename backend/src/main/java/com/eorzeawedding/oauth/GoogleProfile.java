package com.eorzeawedding.oauth;

/** Google 이 알려 준 사용자 정보. subject 는 Google 계정의 고유 번호다. */
public record GoogleProfile(String subject, String email, boolean emailVerified, String name) {
}
