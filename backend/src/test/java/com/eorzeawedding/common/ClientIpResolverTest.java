package com.eorzeawedding.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

    private static MockHttpServletRequest request(String forwardedFor) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        return request;
    }

    @Test
    void 설정이_0이면_헤더를_믿지_않고_직접_연결_주소를_쓴다() {
        assertEquals("10.0.0.1", new ClientIpResolver(0).resolve(request("9.9.9.9")));
    }

    @Test
    void 오른쪽에서_정해진_번째_값을_쓴다() {
        // 프록시가 오른쪽에 덧붙이므로, 맨 왼쪽의 가짜 값은 무시된다.
        ClientIpResolver resolver = new ClientIpResolver(3);
        assertEquals("2.2.2.2", resolver.resolve(request("1.1.1.1, 2.2.2.2, 3.3.3.3, 4.4.4.4")));
        assertEquals("1.1.1.1", new ClientIpResolver(1).resolve(request("8.8.8.8, 1.1.1.1")));
    }

    @Test
    void 값이_모자라거나_없으면_직접_연결_주소로_되돌린다() {
        assertEquals("10.0.0.1", new ClientIpResolver(3).resolve(request("1.1.1.1, 2.2.2.2")));
        assertEquals("10.0.0.1", new ClientIpResolver(1).resolve(request(null)));
        assertEquals("10.0.0.1", new ClientIpResolver(1).resolve(request("  ")));
    }

    @Test
    void 이상한_값은_받지_않는다() {
        assertEquals("10.0.0.1", new ClientIpResolver(1).resolve(request("<script>alert(1)</script>")));
        assertEquals("2001:db8::1", new ClientIpResolver(1).resolve(request("2001:db8::1")));
    }
}
