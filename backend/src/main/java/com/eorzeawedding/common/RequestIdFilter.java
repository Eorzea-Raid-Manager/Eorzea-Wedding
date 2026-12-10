package com.eorzeawedding.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 요청마다 ID 를 붙여 로그에 남기고 응답 헤더(X-Request-Id)로도 돌려준다.
 * 사용자가 "이 시각에 오류가 났다"고 알려 줄 때 해당 요청의 로그를 바로 찾기 위한 것이다.
 * 요청 한 줄 로그에는 쿼리 문자열을 남기지 않고, 주소에 비밀 값이 들어가는 경로는 가린다.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    private static final Logger log = LoggerFactory.getLogger(RequestIdFilter.class);
    private static final Pattern SAFE_ID = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String incoming = request.getHeader(HEADER);
        String id = incoming != null && SAFE_ID.matcher(incoming).matches()
                ? incoming
                : UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        MDC.put(MDC_KEY, id);
        response.setHeader(HEADER, id);
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            String path = request.getRequestURI();
            if (!"/actuator/health".equals(path)) {
                long ms = (System.nanoTime() - start) / 1_000_000;
                log.info("{} {} {} {}ms", request.getMethod(), maskSecrets(path), response.getStatus(), ms);
            }
            MDC.remove(MDC_KEY);
        }
    }

    /** 초대 토큰과 사진 키는 주소에 들어 있으므로 로그에는 남기지 않는다. */
    static String maskSecrets(String path) {
        if (path.startsWith("/api/invites/")) {
            return "/api/invites/*";
        }
        if (path.startsWith("/api/inquiries/t/")) {
            return "/api/inquiries/t/*";
        }
        if (path.startsWith("/api/images/")) {
            return "/api/images/*";
        }
        return path;
    }
}
