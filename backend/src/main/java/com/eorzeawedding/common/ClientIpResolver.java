package com.eorzeawedding.common;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 요청을 보낸 사람의 주소를 구한다. 회신·방명록·로그인의 횟수 제한이 이 값을 기준으로 센다.
 *
 * 프록시(Cloud Run, 프론트 서버)를 거치면 서버가 보는 직접 연결 주소는 프록시의 것이다.
 * X-Forwarded-For 는 거치는 곳마다 오른쪽에 주소를 덧붙이고, 맨 왼쪽은 보낸 사람이 마음대로 쓸 수 있다.
 * 그래서 "오른쪽에서 몇 번째 값이 실제 접속자인가"를 설정(app.client-ip.trusted-entries)으로 정하고,
 * 그 위치의 값만 믿는다. 0(기본값)이면 헤더를 쓰지 않고 직접 연결 주소를 쓴다. (내 PC 개발용)
 */
@Component
public class ClientIpResolver {

    private static final Logger log = LoggerFactory.getLogger(ClientIpResolver.class);

    private final int trustedEntries;

    public ClientIpResolver(@Value("${app.client-ip.trusted-entries:0}") int trustedEntries) {
        this.trustedEntries = trustedEntries;
    }

    public String resolve(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        if (trustedEntries <= 0) {
            return remote;
        }
        String header = request.getHeader("X-Forwarded-For");
        if (header == null || header.isBlank()) {
            return remote;
        }
        String[] parts = header.split(",");
        int index = parts.length - trustedEntries;
        if (index < 0) {
            return remote;
        }
        String ip = parts[index].trim();
        // 값이 이상하면(너무 길거나 공백/제어 문자) 직접 연결 주소로 되돌린다.
        if (ip.isEmpty() || ip.length() > 45 || !ip.matches("[0-9A-Fa-f:.]+")) {
            return remote;
        }
        // 배포 직후 설정이 맞는지 확인할 때만 켠다. (LOGGING_LEVEL_COM_EORZEAWEDDING_COMMON=debug)
        log.debug("접속자 주소 {} (X-Forwarded-For: {}, 설정: 오른쪽 {}번째)", ip, header, trustedEntries);
        return ip;
    }
}
