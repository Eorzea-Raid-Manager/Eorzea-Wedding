package com.eorzeawedding.oauth;

/** Google OAuth 와 주고받는 부분. 테스트에서는 가짜로 바꿔 끼운다. */
public interface GoogleOAuthClient {

    /** 클라이언트 ID·시크릿이 설정되어 있는지. 없으면 Google 로그인은 꺼진다. */
    boolean enabled();

    String authorizeUrl(String state, String codeChallenge, String redirectUri);

    /** 인가 코드를 Google 에 보내 사용자 정보를 받는다. 실패하면 예외를 던진다. */
    GoogleProfile exchange(String code, String codeVerifier, String redirectUri);
}
