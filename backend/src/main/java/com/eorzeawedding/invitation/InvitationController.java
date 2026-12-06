package com.eorzeawedding.invitation;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.invitation.InvitationDtos.InvitationRequest;
import com.eorzeawedding.invitation.InvitationDtos.InvitationResponse;
import com.eorzeawedding.invitation.InvitationDtos.PublicInvitationResponse;
import com.eorzeawedding.invitation.InvitationDtos.PublishRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InvitationController {

    private final InvitationService service;

    public InvitationController(InvitationService service) {
        this.service = service;
    }

    @PutMapping("/api/weddings/{weddingId}/invitation")
    public InvitationResponse save(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                                   @Valid @RequestBody InvitationRequest request) {
        return service.save(Principals.userId(jwt), weddingId, request);
    }

    @GetMapping("/api/weddings/{weddingId}/invitation")
    public InvitationResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return service.get(Principals.userId(jwt), weddingId);
    }

    @PostMapping("/api/weddings/{weddingId}/invitation/publish")
    public InvitationResponse publish(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                                      @Valid @RequestBody PublishRequest request) {
        return service.publish(Principals.userId(jwt), weddingId, request);
    }

    @PostMapping("/api/weddings/{weddingId}/invitation/unpublish")
    public InvitationResponse unpublish(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return service.unpublish(Principals.userId(jwt), weddingId);
    }

    /** 하객이 로그인 없이 보는 공개 청첩장. */
    @GetMapping("/api/invitations/{slug}")
    public PublicInvitationResponse getPublic(@PathVariable String slug) {
        return service.getPublic(slug);
    }
}
