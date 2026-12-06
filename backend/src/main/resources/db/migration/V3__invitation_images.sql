-- 청첩장에 쓰는 사진. 파일 자체는 저장소(로컬 디스크 또는 Cloud Storage)에 두고, 여기에는 목록만 둔다.
-- object_key 는 추측할 수 없는 무작위 값이며, 하객이 볼 수 있도록 주소를 알면 누구나 조회한다.
CREATE TABLE invitation_images (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wedding_id   BIGINT      NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    uploader_id  BIGINT      NOT NULL REFERENCES users (id),
    object_key   VARCHAR(40) NOT NULL UNIQUE,
    content_type VARCHAR(30) NOT NULL CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp')),
    size_bytes   INTEGER     NOT NULL CHECK (size_bytes > 0),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_invitation_images_wedding ON invitation_images (wedding_id);
