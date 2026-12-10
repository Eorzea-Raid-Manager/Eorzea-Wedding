package com.eorzeawedding.inquiry;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.inquiry.InquiryDtos.AdminInquiry;
import com.eorzeawedding.inquiry.InquiryDtos.AdminUpdateRequest;
import com.eorzeawedding.inquiry.InquiryDtos.MessageRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 운영자의 문의 처리. 운영자가 아니면 404. */
@RestController
public class InquiryAdminController {

    private final InquiryService service;

    public InquiryAdminController(InquiryService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/inquiries")
    public List<AdminInquiry> list(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") String status) {
        return service.adminList(Principals.userId(jwt), status);
    }

    @PostMapping("/api/admin/inquiries/{id}/reply")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reply(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                      @Valid @RequestBody MessageRequest request) {
        service.adminReply(Principals.userId(jwt), id, request.body());
    }

    @PutMapping("/api/admin/inquiries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                       @Valid @RequestBody AdminUpdateRequest request) {
        service.adminUpdate(Principals.userId(jwt), id, request.status(), request.note());
    }
}
