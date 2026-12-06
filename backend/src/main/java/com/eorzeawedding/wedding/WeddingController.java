package com.eorzeawedding.wedding;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.wedding.WeddingDtos.WeddingRequest;
import com.eorzeawedding.wedding.WeddingDtos.WeddingResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/weddings")
public class WeddingController {

    private final WeddingService service;

    public WeddingController(WeddingService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<WeddingResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                  @Valid @RequestBody WeddingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(Principals.userId(jwt), request));
    }

    @GetMapping
    public List<WeddingResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(Principals.userId(jwt));
    }

    @GetMapping("/{id}")
    public WeddingResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.get(Principals.userId(jwt), id);
    }

    @PatchMapping("/{id}")
    public WeddingResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                  @Valid @RequestBody WeddingRequest request) {
        return service.update(Principals.userId(jwt), id, request);
    }

    @PostMapping("/{id}/complete")
    public WeddingResponse complete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.complete(Principals.userId(jwt), id);
    }

    @PostMapping("/{id}/reopen")
    public WeddingResponse reopen(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.reopen(Principals.userId(jwt), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(Principals.userId(jwt), id);
        return ResponseEntity.noContent().build();
    }
}
