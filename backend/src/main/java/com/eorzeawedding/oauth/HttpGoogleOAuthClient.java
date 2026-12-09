package com.eorzeawedding.oauth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Google OAuth 2.0 인가 코드 흐름(PKCE 포함). 요청 범위는 openid, email, profile 뿐이다.
 * ID 토큰은 Google 토큰 서버에서 HTTPS 로 직접 받은 것이라 서명을 다시 검증하지 않고,
 * 발급자(iss), 대상(aud), 만료(exp)만 확인한다.
 */
@Component
public class HttpGoogleOAuthClient implements GoogleOAuthClient {

    private static final String AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final URI TOKEN_URI = URI.create("https://oauth2.googleapis.com/token");

    private final String clientId;
    private final String clientSecret;
    private final ObjectMapper mapper;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public HttpGoogleOAuthClient(@Value("${app.oauth.google.client-id:}") String clientId,
                                 @Value("${app.oauth.google.client-secret:}") String clientSecret,
                                 ObjectMapper mapper) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clientSecret = clientSecret == null ? "" : clientSecret.trim();
        this.mapper = mapper;
    }

    @Override
    public boolean enabled() {
        return !clientId.isEmpty() && !clientSecret.isEmpty();
    }

    @Override
    public String authorizeUrl(String state, String codeChallenge, String redirectUri) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("client_id", clientId);
        params.put("redirect_uri", redirectUri);
        params.put("response_type", "code");
        params.put("scope", "openid email profile");
        params.put("state", state);
        params.put("code_challenge", codeChallenge);
        params.put("code_challenge_method", "S256");
        params.put("prompt", "select_account");
        return AUTH_URL + "?" + form(params);
    }

    @Override
    public GoogleProfile exchange(String code, String codeVerifier, String redirectUri) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("code", code);
        params.put("client_id", clientId);
        params.put("client_secret", clientSecret);
        params.put("redirect_uri", redirectUri);
        params.put("grant_type", "authorization_code");
        params.put("code_verifier", codeVerifier);
        try {
            HttpRequest request = HttpRequest.newBuilder(TOKEN_URI)
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form(params)))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("Google 토큰 교환 실패: status=" + response.statusCode());
            }
            String idToken = mapper.readTree(response.body()).path("id_token").asText("");
            return parseIdToken(idToken);
        } catch (IOException e) {
            throw new IllegalStateException("Google 과 통신하지 못했습니다.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Google 통신이 중단되었습니다.", e);
        }
    }

    private GoogleProfile parseIdToken(String idToken) throws IOException {
        String[] parts = idToken.split("\\.");
        if (parts.length != 3) {
            throw new IllegalStateException("ID 토큰 형식이 올바르지 않습니다.");
        }
        JsonNode claims = mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
        String iss = claims.path("iss").asText("");
        if (!iss.equals("https://accounts.google.com") && !iss.equals("accounts.google.com")) {
            throw new IllegalStateException("ID 토큰 발급자가 올바르지 않습니다.");
        }
        if (!clientId.equals(claims.path("aud").asText(""))) {
            throw new IllegalStateException("ID 토큰 대상이 올바르지 않습니다.");
        }
        if (claims.path("exp").asLong(0) <= Instant.now().getEpochSecond()) {
            throw new IllegalStateException("ID 토큰이 만료되었습니다.");
        }
        String subject = claims.path("sub").asText("");
        if (subject.isEmpty()) {
            throw new IllegalStateException("ID 토큰에 사용자 번호가 없습니다.");
        }
        return new GoogleProfile(subject, claims.path("email").asText(""),
                claims.path("email_verified").asBoolean(false), claims.path("name").asText(""));
    }

    private static String form(Map<String, String> params) {
        return params.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
                        + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }
}
