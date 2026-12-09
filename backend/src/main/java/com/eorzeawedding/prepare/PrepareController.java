package com.eorzeawedding.prepare;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.prepare.PrepareDtos.ChecklistItemResponse;
import com.eorzeawedding.prepare.PrepareDtos.ChecklistPatch;
import com.eorzeawedding.prepare.PrepareDtos.ChecklistRequest;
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

/** 결혼 준비 도구: 체크리스트. */
@RestController
public class PrepareController {

    private final ChecklistService checklist;
    private final DashboardService dashboard;

    public PrepareController(ChecklistService checklist, DashboardService dashboard) {
        this.checklist = checklist;
        this.dashboard = dashboard;
    }

    @GetMapping("/api/weddings/{weddingId}/dashboard")
    public DashboardService.Dashboard dashboard(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return dashboard.get(Principals.userId(jwt), weddingId);
    }

    @GetMapping("/api/weddings/{weddingId}/checklist")
    public List<ChecklistItemResponse> listChecklist(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return checklist.list(Principals.userId(jwt), weddingId);
    }

    @PostMapping("/api/weddings/{weddingId}/checklist")
    @ResponseStatus(HttpStatus.CREATED)
    public ChecklistItemResponse addChecklist(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                                              @Valid @RequestBody ChecklistRequest request) {
        return checklist.add(Principals.userId(jwt), weddingId, request);
    }

    @PostMapping("/api/weddings/{weddingId}/checklist/defaults")
    public List<ChecklistItemResponse> addDefaults(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        return checklist.addDefaults(Principals.userId(jwt), weddingId);
    }

    @PatchMapping("/api/weddings/{weddingId}/checklist/{itemId}")
    public ChecklistItemResponse updateChecklist(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                                                 @PathVariable Long itemId,
                                                 @Valid @RequestBody ChecklistPatch patch) {
        return checklist.update(Principals.userId(jwt), weddingId, itemId, patch);
    }

    @DeleteMapping("/api/weddings/{weddingId}/checklist/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteChecklist(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                                @PathVariable Long itemId) {
        checklist.delete(Principals.userId(jwt), weddingId, itemId);
    }
}
