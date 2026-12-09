package com.eorzeawedding.rsvp;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.common.ClientIpResolver;
import com.eorzeawedding.rsvp.RsvpDtos.RsvpList;
import com.eorzeawedding.rsvp.RsvpDtos.RsvpRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RsvpController {

    private final RsvpService service;
    private final ClientIpResolver clientIp;

    public RsvpController(RsvpService service, ClientIpResolver clientIp) {
        this.service = service;
        this.clientIp = clientIp;
    }

    /** 하객이 로그인 없이 보내는 참석 회신. */
    @PostMapping("/api/invitations/{slug}/responses")
    @ResponseStatus(HttpStatus.CREATED)
    public void submit(@PathVariable String slug, @Valid @RequestBody RsvpRequest request,
                       HttpServletRequest http) {
        service.submit(slug, request, clientIp.resolve(http));
    }

    @GetMapping("/api/weddings/{weddingId}/responses")
    public RsvpList list(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return service.list(Principals.userId(jwt), weddingId);
    }

    @GetMapping("/api/weddings/{weddingId}/responses.csv")
    public ResponseEntity<byte[]> csv(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        byte[] body = service.csv(Principals.userId(jwt), weddingId).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rsvp.csv\"")
                .body(body);
    }

    @DeleteMapping("/api/weddings/{weddingId}/responses/{responseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                       @PathVariable Long responseId) {
        service.delete(Principals.userId(jwt), weddingId, responseId);
    }
}
