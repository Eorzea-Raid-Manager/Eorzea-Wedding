package com.eorzeawedding.auth;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 인증 설정. 값은 application*.yml 의 app.auth.* 에서 읽는다.
 * jwtSecret 은 환경 변수(JWT_SECRET)로 주입하고 저장소에 넣지 않는다.
 */
@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
        String jwtSecret,
        Duration accessTtl,
        Duration refreshTtl,
        boolean cookieSecure) {
}
