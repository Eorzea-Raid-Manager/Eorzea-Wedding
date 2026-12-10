-- 언약시트 대표 사진(최대 3장). 글이 지워지면 기록도 함께 지워지고, 파일은 서버가 따로 지운다.
CREATE TABLE sheet_photos (
    id            BIGSERIAL PRIMARY KEY,
    sheet_id      BIGINT       NOT NULL REFERENCES sheets (id) ON DELETE CASCADE,
    object_key    VARCHAR(64)  NOT NULL UNIQUE,
    content_type  VARCHAR(30)  NOT NULL,
    size_bytes    INTEGER      NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_sheet_photos_sheet ON sheet_photos (sheet_id);
