package com.eorzeawedding.admin;

import com.eorzeawedding.admin.AdminDtos.AdminInvitation;
import com.eorzeawedding.admin.AdminDtos.AdminLog;
import com.eorzeawedding.admin.AdminDtos.AdminUser;
import com.eorzeawedding.admin.AdminDtos.Overview;
import com.eorzeawedding.admin.AdminDtos.PageOf;
import com.eorzeawedding.admin.AdminDtos.BanReleaseRequest;
import com.eorzeawedding.admin.AdminDtos.ReasonRequest;
import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.report.ReportDtos.ActionRequest;
import com.eorzeawedding.report.ReportDtos.AdminReport;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminController {

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/reports")
    public List<AdminReport> reports(@AuthenticationPrincipal Jwt jwt) {
        return service.openReports(Principals.userId(jwt));
    }

    @PostMapping("/api/admin/reports/{reportId}/action")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void act(@AuthenticationPrincipal Jwt jwt, @PathVariable Long reportId,
                    @Valid @RequestBody ActionRequest request) {
        service.act(Principals.userId(jwt), reportId, request.action());
    }

    @GetMapping("/api/admin/overview")
    public Overview overview(@AuthenticationPrincipal Jwt jwt) {
        return service.overview(Principals.userId(jwt));
    }

    @GetMapping("/api/admin/users")
    public PageOf<AdminUser> users(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") String q,
                                   @RequestParam(defaultValue = "0") int page) {
        return service.searchUsers(Principals.userId(jwt), q, page);
    }

    @PostMapping("/api/admin/users/{userId}/suspend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void suspend(@AuthenticationPrincipal Jwt jwt, @PathVariable Long userId,
                        @Valid @RequestBody ReasonRequest request) {
        service.suspendUser(Principals.userId(jwt), userId, request.reason());
    }

    @PostMapping("/api/admin/users/{userId}/unsuspend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsuspend(@AuthenticationPrincipal Jwt jwt, @PathVariable Long userId) {
        service.unsuspendUser(Principals.userId(jwt), userId);
    }

    @PostMapping("/api/admin/users/{userId}/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@AuthenticationPrincipal Jwt jwt, @PathVariable Long userId,
                           @Valid @RequestBody ReasonRequest request) {
        service.deleteUser(Principals.userId(jwt), userId, request.reason());
    }

    /** 강제 탈퇴로 막힌 이메일의 재가입 차단을 푼다. 막혀 있지 않은 이메일이면 404. */
    @PostMapping("/api/admin/email-bans/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void releaseEmailBan(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BanReleaseRequest request) {
        service.releaseEmailBan(Principals.userId(jwt), request.email(), request.reason());
    }

    @GetMapping("/api/admin/invitations")
    public PageOf<AdminInvitation> invitations(@AuthenticationPrincipal Jwt jwt,
                                               @RequestParam(defaultValue = "") String q,
                                               @RequestParam(defaultValue = "0") int page) {
        return service.searchInvitations(Principals.userId(jwt), q, page);
    }

    @PostMapping("/api/admin/invitations/{weddingId}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void block(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                      @Valid @RequestBody ReasonRequest request) {
        service.setInvitationBlocked(Principals.userId(jwt), weddingId, true, request.reason());
    }

    @PostMapping("/api/admin/invitations/{weddingId}/unblock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId) {
        service.setInvitationBlocked(Principals.userId(jwt), weddingId, false, null);
    }

    @GetMapping("/api/admin/actions")
    public List<AdminLog> actions(@AuthenticationPrincipal Jwt jwt) {
        return service.recentActions(Principals.userId(jwt));
    }
}
