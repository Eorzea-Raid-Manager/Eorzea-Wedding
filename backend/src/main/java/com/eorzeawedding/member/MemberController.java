package com.eorzeawedding.member;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.member.MemberDtos.AcceptResult;
import com.eorzeawedding.member.MemberDtos.InviteCreated;
import com.eorzeawedding.member.MemberDtos.InvitePreview;
import com.eorzeawedding.member.MemberDtos.InviteRequest;
import com.eorzeawedding.member.MemberDtos.MemberResponse;
import com.eorzeawedding.member.MemberDtos.PendingInvite;
import com.eorzeawedding.member.MemberDtos.PermissionRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MemberController {

    private final MemberService service;

    public MemberController(MemberService service) {
        this.service = service;
    }

    @PostMapping("/api/weddings/{weddingId}/invites")
    @ResponseStatus(HttpStatus.CREATED)
    public InviteCreated createInvite(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                                      @Valid @RequestBody InviteRequest request) {
        return service.createInvite(Principals.userId(jwt), weddingId, request);
    }

    @GetMapping("/api/weddings/{weddingId}/invites")
    public List<PendingInvite> listInvites(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return service.listInvites(Principals.userId(jwt), weddingId);
    }

    @DeleteMapping("/api/weddings/{weddingId}/invites/{inviteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeInvite(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                             @PathVariable Long inviteId) {
        service.revokeInvite(Principals.userId(jwt), weddingId, inviteId);
    }

    @GetMapping("/api/invites/{token}")
    public InvitePreview preview(@AuthenticationPrincipal Jwt jwt, @PathVariable String token) {
        return service.preview(Principals.userId(jwt), token);
    }

    @PostMapping("/api/invites/{token}/accept")
    public AcceptResult accept(@AuthenticationPrincipal Jwt jwt, @PathVariable String token) {
        return service.accept(Principals.userId(jwt), token);
    }

    @GetMapping("/api/weddings/{weddingId}/members")
    public List<MemberResponse> listMembers(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return service.listMembers(Principals.userId(jwt), weddingId);
    }

    @PatchMapping("/api/weddings/{weddingId}/members/{userId}")
    public MemberResponse changePermission(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                                           @PathVariable Long userId,
                                           @Valid @RequestBody PermissionRequest request) {
        return service.changePermission(Principals.userId(jwt), weddingId, userId, request.permission());
    }

    @DeleteMapping("/api/weddings/{weddingId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId, @PathVariable Long userId) {
        service.remove(Principals.userId(jwt), weddingId, userId);
    }
}
