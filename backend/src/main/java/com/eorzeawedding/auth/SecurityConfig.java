package com.eorzeawedding.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

@Configuration
@EnableConfigurationProperties(AuthProperties.class)
public class SecurityConfig {

    public static final String ACCESS_COOKIE = "access_token";
    public static final String REFRESH_COOKIE = "refresh_token";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // CSRF: 인증 쿠키는 SameSite=Lax 이고, 프론트엔드가 같은 출처(/api 프록시)로 호출하는 것을 전제로 한다.
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/api/auth/**", "/api/invitation/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/invitations/**", "/api/images/**", "/api/notices", "/api/notices/*")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/internal/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/inquiries").permitAll()
                        .requestMatchers("/api/inquiries/t/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/invitations/*/responses", "/api/invitations/*/guestbook",
                                "/api/invitations/*/report", "/api/invitations/*/guestbook/*/report")
                        .permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(cookieTokenResolver())
                        .jwt(Customizer.withDefaults()));
        return http.build();
    }

    /** Authorization 헤더가 아니라 HttpOnly 쿠키에서 액세스 토큰을 읽는다. */
    private BearerTokenResolver cookieTokenResolver() {
        return request -> {
            // 로그인이 필요 없는 주소는 만료되거나 잘못된 쿠키가 있어도 막지 않는다.
            // (인증 API, 템플릿 옵션, 하객이 보는 공개 청첩장)
            if (isPublicPath(request)) {
                return null;
            }
            Cookie[] cookies = request.getCookies();
            if (cookies == null) {
                return null;
            }
            for (Cookie cookie : cookies) {
                if (ACCESS_COOKIE.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
            return null;
        };
    }

    private static boolean isPublicPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path.startsWith("/api/auth/") || path.startsWith("/api/invitation/") || path.equals("/actuator/health")) {
            return true;
        }
        if (HttpMethod.POST.matches(request.getMethod())) {
            return path.startsWith("/api/internal/") || path.equals("/api/inquiries")
                    || path.startsWith("/api/inquiries/t/") || path.startsWith("/api/invitations/")
                    && (path.endsWith("/responses") || path.endsWith("/guestbook") || path.endsWith("/report"));
        }
        return HttpMethod.GET.matches(request.getMethod()) && (path.startsWith("/api/invitations/") || path.startsWith("/api/images/")
                || path.startsWith("/api/inquiries/t/") || path.startsWith("/api/notices"));
    }

    @Bean
    SecretKey jwtSecretKey(AuthProperties props) {
        if (props.jwtSecret() == null) {
            throw new IllegalStateException("app.auth.jwt-secret(JWT_SECRET)이 설정되지 않았습니다.");
        }
        byte[] bytes = props.jwtSecret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.auth.jwt-secret 은 32바이트 이상이어야 합니다.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
