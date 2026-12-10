package com.eorzeawedding.image;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.wedding.Permission;
import com.eorzeawedding.wedding.WeddingAccess;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageService {

    public static final long MAX_BYTES = 10L * 1024 * 1024;
    public static final int MAX_PER_WEDDING = 40;
    public static final String URL_PREFIX = "/api/images/";

    private final InvitationImageRepository images;
    private final ImageStorage storage;
    private final WeddingAccess access;

    public ImageService(InvitationImageRepository images, ImageStorage storage, WeddingAccess access) {
        this.images = images;
        this.storage = storage;
        this.access = access;
    }

    public record Uploaded(String key, String url) {
    }

    public record Loaded(byte[] data, String contentType) {
    }

    @Transactional
    public Uploaded upload(Long userId, Long weddingId, MultipartFile file) {
        access.require(userId, weddingId, Permission.WRITE);
        if (file == null || file.isEmpty()) {
            throw invalid("사진 파일을 선택해 주세요.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw invalid("사진은 10MB 이하만 올릴 수 있습니다.");
        }
        if (images.countByWeddingId(weddingId) >= MAX_PER_WEDDING) {
            throw invalid("사진은 청첩장마다 " + MAX_PER_WEDDING + "장까지 올릴 수 있습니다.");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw invalid("사진을 읽지 못했습니다.");
        }
        // 파일 이름과 클라이언트가 보낸 형식은 믿지 않고, 파일 내용으로 형식을 판단한다.
        String type = ImageTypes.detect(data);
        if (type == null) {
            throw invalid("JPG, PNG, WebP 사진만 올릴 수 있습니다.");
        }
        // 촬영 위치·기기 정보 같은 메타데이터는 저장하기 전에 지운다. 공개 청첩장에 그대로 나가지 않게 한다.
        data = ImageSanitizer.strip(type, data);
        String key = UUID.randomUUID().toString();
        storage.put(key, data);
        try {
            images.save(new InvitationImage(weddingId, userId, key, type, data.length));
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
        return new Uploaded(key, URL_PREFIX + key);
    }

    @Transactional
    public void delete(Long userId, Long weddingId, String key) {
        access.require(userId, weddingId, Permission.WRITE);
        InvitationImage image = images.findByObjectKeyAndWeddingId(key, weddingId)
                .orElseThrow(WeddingAccess::notFound);
        images.delete(image);
        storage.delete(key);
    }

    /**
     * 청첩장에 쓰지 않는 사진을 지운다. (올렸다가 바꾸거나 뺀 사진)
     * 파일은 DB 변경이 확정된 뒤에 지워서, 저장이 실패했는데 파일만 사라지는 일이 없게 한다.
     */
    @Transactional
    public void retainOnly(Long weddingId, Set<String> keepKeys) {
        for (InvitationImage image : images.findAllByWeddingId(weddingId)) {
            String key = image.getObjectKey();
            if (keepKeys.contains(key)) {
                continue;
            }
            images.delete(image);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        storage.delete(key);
                    }
                });
            } else {
                storage.delete(key);
            }
        }
    }

    /** 하객도 보는 사진. 주소(무작위 키)를 알아야 볼 수 있다. */
    @Transactional(readOnly = true)
    public Loaded load(String key) {
        InvitationImage image = images.findByObjectKey(key).orElseThrow(WeddingAccess::notFound);
        byte[] data = storage.get(key);
        if (data == null) {
            throw WeddingAccess.notFound();
        }
        return new Loaded(data, image.getContentType());
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }
}
