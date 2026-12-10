package com.eorzeawedding.notice;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.notice.NoticeDtos.NoticeRequest;
import com.eorzeawedding.notice.NoticeDtos.NoticeSummary;
import com.eorzeawedding.notice.NoticeDtos.NoticeView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 공지 읽기는 로그인이 필요 없다. 쓰기는 운영자만(아니면 404). */
@RestController
public class NoticeController {

    private final NoticeService service;

    public NoticeController(NoticeService service) {
        this.service = service;
    }

    @GetMapping("/api/notices")
    public List<NoticeSummary> list() {
        return service.list();
    }

    @GetMapping("/api/notices/{id}")
    public NoticeView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/api/admin/notices")
    @ResponseStatus(HttpStatus.CREATED)
    public NoticeView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NoticeRequest request) {
        return service.create(Principals.userId(jwt), request);
    }

    @PutMapping("/api/admin/notices/{id}")
    public NoticeView update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                             @Valid @RequestBody NoticeRequest request) {
        return service.update(Principals.userId(jwt), id, request);
    }

    @DeleteMapping("/api/admin/notices/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(Principals.userId(jwt), id);
    }
}
