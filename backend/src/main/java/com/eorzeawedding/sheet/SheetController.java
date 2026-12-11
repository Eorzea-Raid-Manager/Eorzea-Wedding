package com.eorzeawedding.sheet;

import com.eorzeawedding.auth.Principals;
import com.eorzeawedding.sheet.SheetDtos.AdminSheetReport;
import com.eorzeawedding.sheet.SheetDtos.ActionRequest;
import com.eorzeawedding.sheet.SheetDtos.ApplicationView;
import com.eorzeawedding.sheet.SheetDtos.AppliedView;
import com.eorzeawedding.sheet.SheetDtos.ApplyRequest;
import com.eorzeawedding.sheet.SheetDtos.BlockView;
import com.eorzeawedding.sheet.SheetDtos.SavedSearchView;
import com.eorzeawedding.sheet.SheetDtos.SearchRequest;
import com.eorzeawedding.sheet.SheetDtos.HiddenRequest;
import com.eorzeawedding.sheet.SheetDtos.ReportRequest;
import com.eorzeawedding.sheet.SheetDtos.SchemaResponse;
import com.eorzeawedding.sheet.SheetDtos.SheetPage;
import com.eorzeawedding.sheet.SheetDtos.SheetRequest;
import com.eorzeawedding.sheet.SheetDtos.SheetView;
import com.eorzeawedding.sheet.SheetDtos.StatusRequest;
import com.eorzeawedding.sheet.SheetDtos.PhotoFocus;
import com.eorzeawedding.sheet.SheetDtos.PhotoList;
import java.util.List;
import java.util.Map;
import java.time.Duration;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RestController;

/** 언약시트. 모두 로그인이 필요하다. */
@RestController
public class SheetController {

    private final SheetService service;
    private final SheetPhotoService photoService;

    public SheetController(SheetService service, SheetPhotoService photoService) {
        this.service = service;
        this.photoService = photoService;
    }

    @GetMapping("/api/sheets/schema")
    public SchemaResponse schema() {
        return service.schema();
    }

    @GetMapping("/api/sheets")
    public SheetPage list(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> params) {
        return service.list(Principals.userId(jwt), params);
    }

    @GetMapping("/api/sheets/mine")
    public List<SheetView> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.mine(Principals.userId(jwt));
    }

    @GetMapping("/api/sheets/applied")
    public List<AppliedView> applied(@AuthenticationPrincipal Jwt jwt) {
        return service.applied(Principals.userId(jwt));
    }

    @PostMapping("/api/sheets")
    @ResponseStatus(HttpStatus.CREATED)
    public SheetView create(@AuthenticationPrincipal Jwt jwt, @RequestBody SheetRequest request) {
        return service.create(Principals.userId(jwt), request);
    }

    @GetMapping("/api/sheets/{id}")
    public SheetView detail(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.detail(Principals.userId(jwt), id);
    }

    @PutMapping("/api/sheets/{id}")
    public SheetView update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                            @RequestBody SheetRequest request) {
        return service.update(Principals.userId(jwt), id, request);
    }

    @PostMapping("/api/sheets/{id}/publish")
    public SheetView publish(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.publish(Principals.userId(jwt), id);
    }

    @PostMapping("/api/sheets/{id}/unpublish")
    public SheetView unpublish(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.unpublish(Principals.userId(jwt), id);
    }

    @PutMapping("/api/sheets/{id}/status")
    public SheetView status(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                            @RequestBody StatusRequest request) {
        return service.setStatus(Principals.userId(jwt), id, request.status());
    }

    @DeleteMapping("/api/sheets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(Principals.userId(jwt), id);
    }

    @PostMapping("/api/sheets/{id}/apply")
    @ResponseStatus(HttpStatus.CREATED)
    public SheetView apply(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                           @RequestBody ApplyRequest request) {
        return service.apply(Principals.userId(jwt), id, request);
    }

    @DeleteMapping("/api/sheets/{id}/apply")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.withdraw(Principals.userId(jwt), id);
    }

    @GetMapping("/api/sheets/{id}/applications")
    public List<ApplicationView> applications(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                              @RequestParam(value = "sort", defaultValue = "recent") String sort) {
        return service.applicationsOf(Principals.userId(jwt), id, sort);
    }

    @PostMapping("/api/sheets/{id}/bump")
    public SheetView bump(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.bump(Principals.userId(jwt), id);
    }

    // ---- 차단 ----

    @GetMapping("/api/sheets/blocks")
    public List<BlockView> blocks(@AuthenticationPrincipal Jwt jwt) {
        return service.blocksOf(Principals.userId(jwt));
    }

    @DeleteMapping("/api/sheets/blocks/{blockId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@AuthenticationPrincipal Jwt jwt, @PathVariable Long blockId) {
        service.unblock(Principals.userId(jwt), blockId);
    }

    @PostMapping("/api/sheets/{id}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void blockOwner(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.blockOwner(Principals.userId(jwt), id);
    }

    @PostMapping("/api/sheets/{id}/applications/{applicationId}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void blockApplicant(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                               @PathVariable Long applicationId) {
        service.blockApplicant(Principals.userId(jwt), id, applicationId);
    }

    // ---- 저장한 검색 ----

    @GetMapping("/api/sheets/searches")
    public List<SavedSearchView> searches(@AuthenticationPrincipal Jwt jwt) {
        return service.savedSearches(Principals.userId(jwt));
    }

    @PostMapping("/api/sheets/searches")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedSearchView saveSearch(@AuthenticationPrincipal Jwt jwt, @RequestBody SearchRequest request) {
        return service.saveSearch(Principals.userId(jwt), request);
    }

    @DeleteMapping("/api/sheets/searches/{searchId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSearch(@AuthenticationPrincipal Jwt jwt, @PathVariable Long searchId) {
        service.deleteSearch(Principals.userId(jwt), searchId);
    }

    @PostMapping("/api/sheets/{id}/applications/{applicationId}/accept")
    public ApplicationView accept(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                  @PathVariable Long applicationId) {
        return service.accept(Principals.userId(jwt), id, applicationId);
    }

    @PostMapping("/api/sheets/{id}/applications/{applicationId}/decline")
    public ApplicationView decline(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                   @PathVariable Long applicationId) {
        return service.decline(Principals.userId(jwt), id, applicationId);
    }

    @PostMapping("/api/sheets/{id}/report")
    @ResponseStatus(HttpStatus.CREATED)
    public void report(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                       @RequestBody ReportRequest request) {
        service.report(Principals.userId(jwt), id, request);
    }

    // ---- 운영자 ----

    @GetMapping("/api/admin/sheet-reports")
    public List<AdminSheetReport> adminReports(@AuthenticationPrincipal Jwt jwt) {
        return service.openReports(Principals.userId(jwt));
    }

    @PostMapping("/api/admin/sheet-reports/{reportId}/action")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminAct(@AuthenticationPrincipal Jwt jwt, @PathVariable Long reportId,
                         @RequestBody ActionRequest request) {
        service.act(Principals.userId(jwt), reportId, request.action());
    }

    @GetMapping("/api/admin/sheets/hidden")
    public List<SheetDtos.AdminHiddenSheet> adminHiddenSheets(@AuthenticationPrincipal Jwt jwt) {
        return service.hiddenSheets(Principals.userId(jwt));
    }

    @PutMapping("/api/admin/sheets/{id}/hidden")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminHidden(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                            @RequestBody HiddenRequest request) {
        service.setHidden(Principals.userId(jwt), id, request.hidden());
    }

    // ---- 대표 사진 ----

    @PostMapping("/api/sheets/{id}/photos")
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoList uploadPhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                 @RequestParam("file") MultipartFile file,
                                 @RequestParam(value = "noNameplate", defaultValue = "false") boolean noNameplate) {
        List<Long> ids = photoService.upload(Principals.userId(jwt), id, file, noNameplate);
        return new PhotoList(ids, photoService.focusOf(id));
    }

    @DeleteMapping("/api/sheets/{id}/photos/{photoId}")
    public PhotoList deletePhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long photoId) {
        List<Long> ids = photoService.delete(Principals.userId(jwt), id, photoId);
        return new PhotoList(ids, photoService.focusOf(id));
    }

    /** 사진을 틀에 맞춰 보여 줄 위치와 확대를 정한다. 글쓴이만. */
    @PutMapping("/api/sheets/{id}/photos/{photoId}/focus")
    public PhotoList focusPhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                @PathVariable Long photoId, @RequestBody PhotoFocus focus) {
        photoService.setFocus(Principals.userId(jwt), id, photoId, focus);
        return new PhotoList(photoService.idsOf(id), photoService.focusOf(id));
    }

    @GetMapping("/api/sheets/{id}/photos/{photoId}")
    public ResponseEntity<byte[]> photo(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                        @PathVariable Long photoId) {
        SheetPhotoService.Loaded image = photoService.load(Principals.userId(jwt), id, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(image.data());
    }
}
