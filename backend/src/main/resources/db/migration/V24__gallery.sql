-- 스크린샷 갤러리. 올린 사람이 공개를 골라 올린 사진이다. 회원이 탈퇴하면 기록이 지워지고, 파일은 서버가 따로 지운다.
CREATE TABLE gallery_posts (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    caption       VARCHAR(100),
    object_key    VARCHAR(64)  NOT NULL UNIQUE,
    content_type  VARCHAR(30)  NOT NULL,
    size_bytes    INTEGER      NOT NULL,
    hidden        BOOLEAN      NOT NULL DEFAULT FALSE,   -- 운영자가 숨긴 사진
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_gallery_posts_listing ON gallery_posts (hidden, id DESC);
CREATE INDEX idx_gallery_posts_owner ON gallery_posts (owner_id);

CREATE TABLE gallery_reports (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    post_id      BIGINT       NOT NULL REFERENCES gallery_posts (id) ON DELETE CASCADE,
    reporter_id  BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason       VARCHAR(20)  NOT NULL,
    detail       VARCHAR(300),
    status       VARCHAR(10)  NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'resolved')),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at  TIMESTAMPTZ,
    UNIQUE (post_id, reporter_id)
);
CREATE INDEX idx_gallery_reports_status ON gallery_reports (status, id DESC);
