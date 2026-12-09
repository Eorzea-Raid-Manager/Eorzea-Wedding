package com.eorzeawedding.report;

import com.eorzeawedding.common.ClientIpResolver;
import com.eorzeawedding.report.ReportDtos.ReportRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 하객용 신고. 로그인이 필요 없다. */
@RestController
public class ReportController {

    private final ReportService service;
    private final ClientIpResolver clientIp;

    public ReportController(ReportService service, ClientIpResolver clientIp) {
        this.service = service;
        this.clientIp = clientIp;
    }

    @PostMapping("/api/invitations/{slug}/report")
    @ResponseStatus(HttpStatus.CREATED)
    public void reportInvitation(@PathVariable String slug, @Valid @RequestBody ReportRequest request,
                                 HttpServletRequest http) {
        service.reportInvitation(slug, request, clientIp.resolve(http));
    }

    @PostMapping("/api/invitations/{slug}/guestbook/{entryId}/report")
    @ResponseStatus(HttpStatus.CREATED)
    public void reportGuestbookEntry(@PathVariable String slug, @PathVariable Long entryId,
                                     @Valid @RequestBody ReportRequest request, HttpServletRequest http) {
        service.reportGuestbookEntry(slug, entryId, request, clientIp.resolve(http));
    }
}
