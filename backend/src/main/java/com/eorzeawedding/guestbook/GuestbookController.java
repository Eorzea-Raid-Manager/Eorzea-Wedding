package com.eorzeawedding.guestbook;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.common.ClientIpResolver;
import com.eorzeawedding.guestbook.GuestbookDtos.GuestbookRequest;
import com.eorzeawedding.guestbook.GuestbookDtos.OwnerEntry;
import com.eorzeawedding.guestbook.GuestbookDtos.PublicEntry;
import com.eorzeawedding.guestbook.GuestbookDtos.VisibilityRequest;
import jakarta.servlet.http.HttpServletRequest;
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
public class GuestbookController {

    private final GuestbookService service;
    private final ClientIpResolver clientIp;

    public GuestbookController(GuestbookService service, ClientIpResolver clientIp) {
        this.service = service;
        this.clientIp = clientIp;
    }

    /** 하객용. 로그인이 필요 없다. */
    @GetMapping("/api/invitations/{slug}/guestbook")
    public List<PublicEntry> listPublic(@PathVariable String slug) {
        return service.listPublic(slug);
    }

    @PostMapping("/api/invitations/{slug}/guestbook")
    @ResponseStatus(HttpStatus.CREATED)
    public void submit(@PathVariable String slug, @Valid @RequestBody GuestbookRequest request,
                       HttpServletRequest http) {
        service.submit(slug, request, clientIp.resolve(http));
    }

    @GetMapping("/api/weddings/{weddingId}/guestbook")
    public List<OwnerEntry> listForOwner(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return service.listForOwner(Principals.userId(jwt), weddingId);
    }

    @PatchMapping("/api/weddings/{weddingId}/guestbook/{entryId}")
    public OwnerEntry setVisibility(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                                    @PathVariable Long entryId, @Valid @RequestBody VisibilityRequest request) {
        return service.setVisibility(Principals.userId(jwt), weddingId, entryId, request.visibility());
    }

    @DeleteMapping("/api/weddings/{weddingId}/guestbook/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId, @PathVariable Long entryId) {
        service.delete(Principals.userId(jwt), weddingId, entryId);
    }
}
