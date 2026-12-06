package com.eorzeawedding.image;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.image.ImageService.Loaded;
import com.eorzeawedding.image.ImageService.Uploaded;
import com.eorzeawedding.wedding.WeddingAccess;
import java.time.Duration;
import java.util.regex.Pattern;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class ImageController {

    private static final Pattern KEY = Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

    private final ImageService service;

    public ImageController(ImageService service) {
        this.service = service;
    }

    @PostMapping("/api/weddings/{weddingId}/images")
    @ResponseStatus(HttpStatus.CREATED)
    public Uploaded upload(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId,
                           @RequestParam("file") MultipartFile file) {
        return service.upload(Principals.userId(jwt), weddingId, file);
    }

    @DeleteMapping("/api/weddings/{weddingId}/images/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long weddingId, @PathVariable String key) {
        service.delete(Principals.userId(jwt), weddingId, requireKey(key));
    }

    @GetMapping("/api/images/{key}")
    public ResponseEntity<byte[]> get(@PathVariable String key) {
        Loaded image = service.load(requireKey(key));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(image.data());
    }

    private static String requireKey(String key) {
        if (!KEY.matcher(key).matches()) {
            throw WeddingAccess.notFound();
        }
        return key;
    }
}
