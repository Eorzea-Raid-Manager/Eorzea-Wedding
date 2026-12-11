package com.eorzeawedding.sheet;

import com.eorzeawedding.admin.AdminGuard;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.auth.EmailVerificationGuard;
import com.eorzeawedding.image.ImageSanitizer;
import com.eorzeawedding.image.ImageStorage;
import com.eorzeawedding.image.ImageTypes;
import java.io.IOException;
import com.eorzeawedding.sheet.SheetDtos.PhotoFocus;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/**
 * 언약시트 대표 사진. 글마다 3장까지, 이름표(캐릭터명)가 보이지 않는 사진만 올린다는 확인을 받는다.
 * 글이 지워지거나 글쓴이가 탈퇴하면 파일도 함께 지운다. 로그인한 사람만 볼 수 있다.
 */
@Service
public class SheetPhotoService {

    public static final int MAX_PER_SHEET = 3;
    public static final long MAX_BYTES = 5L * 1024 * 1024;

    public record Loaded(byte[] data, String contentType) {
    }

    private final SheetRepository sheets;
    private final SheetPhotoRepository photos;
    private final ImageStorage storage;
    private final EmailVerificationGuard verification;
    private final AdminGuard adminGuard;

    public SheetPhotoService(SheetRepository sheets, SheetPhotoRepository photos, ImageStorage storage,
                             EmailVerificationGuard verification, AdminGuard adminGuard) {
        this.sheets = sheets;
        this.photos = photos;
        this.storage = storage;
        this.verification = verification;
        this.adminGuard = adminGuard;
    }

    @Transactional(readOnly = true)
    public List<Long> idsOf(Long sheetId) {
        return photos.findAllBySheetIdOrderByIdAsc(sheetId).stream().map(SheetPhoto::getId).toList();
    }

    /** 사진 번호별 보여 줄 위치. */
    @Transactional(readOnly = true)
    public Map<Long, PhotoFocus> focusOf(Long sheetId) {
        Map<Long, PhotoFocus> out = new LinkedHashMap<>();
        for (SheetPhoto p : photos.findAllBySheetIdOrderByIdAsc(sheetId)) {
            out.put(p.getId(), new PhotoFocus(p.getFocusX(), p.getFocusY(), p.getZoom()));
        }
        return out;
    }

    @Transactional
    public void setFocus(Long userId, Long sheetId, Long photoId, PhotoFocus focus) {
        owned(userId, sheetId);
        if (focus == null || focus.x() == null || focus.y() == null
                || focus.x() < 0 || focus.x() > 100 || focus.y() < 0 || focus.y() > 100) {
            throw invalid("사진 위치가 올바르지 않습니다.");
        }
        int zoom = focus.zoom() == null ? 100 : focus.zoom();
        if (zoom < 100 || zoom > 300) {
            throw invalid("확대는 1배에서 3배 사이로 정해 주세요.");
        }
        SheetPhoto photo = photos.findByIdAndSheetId(photoId, sheetId).orElseThrow(SheetPhotoService::notFound);
        photo.setFocus(focus.x(), focus.y(), zoom);
    }

    @Transactional
    public List<Long> upload(Long userId, Long sheetId, MultipartFile file, boolean noNameplate) {
        verification.require(userId);
        Sheet sheet = owned(userId, sheetId);
        if (!noNameplate) {
            throw invalid("캐릭터 이름표가 보이지 않는 사진인지 확인해 주세요.");
        }
        if (file == null || file.isEmpty()) {
            throw invalid("사진 파일을 선택해 주세요.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw invalid("사진은 5MB 이하만 올릴 수 있습니다.");
        }
        if (photos.countBySheetId(sheet.getId()) >= MAX_PER_SHEET) {
            throw invalid("사진은 모집글마다 " + MAX_PER_SHEET + "장까지 올릴 수 있습니다.");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw invalid("사진을 읽지 못했습니다.");
        }
        String type = ImageTypes.detect(data);
        if (type == null) {
            throw invalid("JPG, PNG, WebP 사진만 올릴 수 있습니다.");
        }
        data = ImageSanitizer.strip(type, data);
        String key = UUID.randomUUID().toString();
        storage.put(key, data);
        try {
            photos.save(new SheetPhoto(sheet.getId(), key, type, data.length));
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
        return idsOf(sheet.getId());
    }

    @Transactional
    public List<Long> delete(Long userId, Long sheetId, Long photoId) {
        owned(userId, sheetId);
        SheetPhoto photo = photos.findByIdAndSheetId(photoId, sheetId).orElseThrow(SheetPhotoService::notFound);
        photos.delete(photo);
        deleteFilesAfterCommit(List.of(photo.getObjectKey()));
        return idsOf(sheetId);
    }

    /** 글을 보는 사람(올라간 글, 숨겨지지 않은 글), 글쓴이, 운영자만 볼 수 있다. 운영자는 숨긴 글의 사진도 신고 검토를 위해 본다. */
    @Transactional(readOnly = true)
    public Loaded load(Long userId, Long sheetId, Long photoId) {
        Sheet sheet = sheets.findById(sheetId).orElseThrow(SheetPhotoService::notFound);
        boolean mine = sheet.getOwnerId().equals(userId);
        if (!mine && (!sheet.isPublished() || sheet.isHidden())) {
            adminGuard.require(userId); // 운영자가 아니면 404
        }
        SheetPhoto photo = photos.findByIdAndSheetId(photoId, sheetId).orElseThrow(SheetPhotoService::notFound);
        byte[] data = storage.get(photo.getObjectKey());
        if (data == null) {
            throw notFound();
        }
        return new Loaded(data, photo.getContentType());
    }

    /** 글을 지울 때 부른다. 사진 기록을 지우고, 파일은 저장이 확정된 뒤 지운다. */
    @Transactional
    public void deleteAllOfSheet(Long sheetId) {
        List<String> keys = photos.findAllBySheetIdOrderByIdAsc(sheetId).stream()
                .map(SheetPhoto::getObjectKey).toList();
        photos.deleteAllBySheet(sheetId);
        deleteFilesAfterCommit(keys);
    }

    /** 탈퇴하는 회원의 모든 글 사진. */
    @Transactional
    public void deleteAllOfOwner(Long ownerId) {
        List<String> keys = photos.findAllOnSheetsOf(ownerId).stream().map(SheetPhoto::getObjectKey).toList();
        photos.deleteAllOnSheetsOf(ownerId);
        deleteFilesAfterCommit(keys);
    }

    private void deleteFilesAfterCommit(List<String> keys) {
        if (keys.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    keys.forEach(storage::delete);
                }
            });
        } else {
            keys.forEach(storage::delete);
        }
    }

    private Sheet owned(Long userId, Long sheetId) {
        return sheets.findById(sheetId).filter(s -> s.getOwnerId().equals(userId))
                .orElseThrow(SheetPhotoService::notFound);
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "찾을 수 없습니다.");
    }
}
