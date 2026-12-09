package com.eorzeawedding.image;

import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageException;
import com.google.cloud.storage.StorageOptions;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Cloud Storage 에 사진을 저장한다. 운영(Cloud Run)에서는 이 구현을 쓴다. (app.storage.type=gcs)
 * 인증은 실행 환경의 서비스 계정(Application Default Credentials)을 쓰므로 키 파일이 필요 없다.
 * 버킷은 비공개로 두고, 사진은 백엔드(/api/images/{key})를 거쳐서만 보인다.
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "gcs")
public class GcsImageStorage implements ImageStorage {

    /** 키는 서버가 만든 UUID 지만, 객체 이름이 엉뚱해지지 않도록 한 번 더 확인한다. */
    private static final Pattern KEY = Pattern.compile("^[A-Za-z0-9-]{1,100}$");

    private final Storage storage;
    private final String bucket;
    private final String prefix;

    @Autowired
    public GcsImageStorage(@Value("${app.storage.gcs.bucket}") String bucket,
                           @Value("${app.storage.gcs.prefix:images/}") String prefix) {
        this(StorageOptions.getDefaultInstance().getService(), bucket, prefix);
    }

    GcsImageStorage(Storage storage, String bucket, String prefix) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalStateException("app.storage.gcs.bucket 을 설정해 주세요. (환경 변수 GCS_BUCKET)");
        }
        this.storage = storage;
        this.bucket = bucket.trim();
        this.prefix = prefix == null ? "" : prefix;
    }

    @Override
    public void put(String key, byte[] data) {
        storage.create(BlobInfo.newBuilder(blobId(key)).build(), data);
    }

    @Override
    public byte[] get(String key) {
        try {
            return storage.readAllBytes(blobId(key));
        } catch (StorageException e) {
            if (e.getCode() == 404) {
                return null;
            }
            throw e;
        }
    }

    @Override
    public void delete(String key) {
        storage.delete(blobId(key));
    }

    private BlobId blobId(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("잘못된 저장소 키입니다.");
        }
        return BlobId.of(bucket, prefix + key);
    }
}
