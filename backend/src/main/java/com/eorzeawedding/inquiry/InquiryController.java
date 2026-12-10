package com.eorzeawedding.inquiry;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.auth.SecurityConfig;
import com.eorzeawedding.common.ClientIpResolver;
import com.eorzeawedding.inquiry.InquiryDtos.Created;
import com.eorzeawedding.inquiry.InquiryDtos.CreateRequest;
import com.eorzeawedding.inquiry.InquiryDtos.InquirySummary;
import com.eorzeawedding.inquiry.InquiryDtos.InquiryView;
import com.eorzeawedding.inquiry.InquiryDtos.MessageRequest;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 사이트 문의. 보내기와 문의 주소(비밀 값)로 보기는 로그인이 필요 없고, 내 문의 목록은 로그인이 필요하다. */
@RestController
public class InquiryController {

    private final InquiryService service;
    private final ClientIpResolver clientIp;
    private final JwtDecoder decoder;

    public InquiryController(InquiryService service, ClientIpResolver clientIp, JwtDecoder decoder) {
        this.service = service;
        this.clientIp = clientIp;
        this.decoder = decoder;
    }

    @PostMapping("/api/inquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public Created create(@Valid @RequestBody CreateRequest request, HttpServletRequest http) {
        return service.create(request, optionalUserId(http), clientIp.resolve(http));
    }

    @GetMapping("/api/inquiries/t/{token}")
    public InquiryView byToken(@PathVariable String token) {
        return service.viewByToken(token);
    }

    @PostMapping("/api/inquiries/t/{token}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public InquiryView replyByToken(@PathVariable String token, @Valid @RequestBody MessageRequest request,
                                    HttpServletRequest http) {
        return service.replyByToken(token, request.body(), clientIp.resolve(http));
    }

    @GetMapping("/api/inquiries/mine")
    public List<InquirySummary> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.mine(Principals.userId(jwt));
    }

    @GetMapping("/api/inquiries/mine/{id}")
    public InquiryView mineDetail(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.mineDetail(Principals.userId(jwt), id);
    }

    @PostMapping("/api/inquiries/mine/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public InquiryView mineReply(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                 @Valid @RequestBody MessageRequest request) {
        return service.mineReply(Principals.userId(jwt), id, request.body());
    }

    /** 공개 주소라 보안 필터가 쿠키를 보지 않으므로, 로그인한 회원이면 여기서 직접 읽는다. 잘못된 쿠키는 비로그인으로 본다. */
    private Long optionalUserId(HttpServletRequest http) {
        Cookie[] cookies = http.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (SecurityConfig.ACCESS_COOKIE.equals(cookie.getName())) {
                try {
                    return Principals.userId(decoder.decode(cookie.getValue()));
                } catch (RuntimeException e) {
                    return null;
                }
            }
        }
        return null;
    }
}
