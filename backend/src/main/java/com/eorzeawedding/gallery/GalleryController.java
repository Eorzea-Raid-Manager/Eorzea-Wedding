package com.eorzeawedding.gallery;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.gallery.GalleryDtos.ActionRequest;
import com.eorzeawedding.gallery.GalleryDtos.AdminGalleryReport;
import com.eorzeawedding.gallery.GalleryDtos.GalleryItem;
import com.eorzeawedding.gallery.GalleryDtos.GalleryPage;
import com.eorzeawedding.gallery.GalleryDtos.ReportRequest;
import java.time.Duration;
import java.util.List;
import org.springframework.http.CacheControl;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 스크린샷 갤러리. 모두 로그인이 필요하다. */
@RestController
public class GalleryController {

    private final GalleryService service;

    public GalleryController(GalleryService service) {
        this.service = service;
    }

    @GetMapping("/api/gallery")
    public GalleryPage list(@AuthenticationPrincipal Jwt jwt, @RequestParam(value = "page", defaultValue = "0") int page) {
        return service.list(Principals.userId(jwt), page);
    }

    @PostMapping("/api/gallery")
    @ResponseStatus(HttpStatus.CREATED)
    public GalleryItem upload(@AuthenticationPrincipal Jwt jwt, @RequestParam("file") MultipartFile file,
                              @RequestParam(value = "caption", required = false) String caption,
                              @RequestParam(value = "noNameplate", defaultValue = "false") boolean noNameplate) {
        return service.upload(Principals.userId(jwt), file, caption, noNameplate);
    }

    @DeleteMapping("/api/gallery/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(Principals.userId(jwt), id);
    }

    @GetMapping("/api/gallery/{id}/image")
    public ResponseEntity<byte[]> image(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        GalleryService.Loaded image = service.load(Principals.userId(jwt), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(image.data());
    }

    @PostMapping("/api/gallery/{id}/report")
    @ResponseStatus(HttpStatus.CREATED)
    public void report(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody ReportRequest request) {
        service.report(Principals.userId(jwt), id, request);
    }

    // ---- 운영자 ----

    @GetMapping("/api/admin/gallery/hidden")
    public List<GalleryDtos.AdminHiddenPhoto> adminHidden(@AuthenticationPrincipal Jwt jwt) {
        return service.hiddenPhotos(Principals.userId(jwt));
    }

    @org.springframework.web.bind.annotation.PutMapping("/api/admin/gallery/{postId}/hidden")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminSetHidden(@AuthenticationPrincipal Jwt jwt, @PathVariable Long postId,
                               @RequestBody GalleryDtos.HiddenRequest request) {
        service.setHidden(Principals.userId(jwt), postId, request.hidden());
    }

    @GetMapping("/api/admin/gallery-reports")
    public List<AdminGalleryReport> adminReports(@AuthenticationPrincipal Jwt jwt) {
        return service.openReports(Principals.userId(jwt));
    }

    @PostMapping("/api/admin/gallery-reports/{reportId}/action")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminAct(@AuthenticationPrincipal Jwt jwt, @PathVariable Long reportId,
                         @RequestBody ActionRequest request) {
        service.act(Principals.userId(jwt), reportId, request.action());
    }
}
