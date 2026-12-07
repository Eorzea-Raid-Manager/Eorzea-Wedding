-- 방명록. 하객이 공개 청첩장에 남기고, 커플이 숨기거나 지울 수 있다.
CREATE TABLE guestbook_entries (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wedding_id  BIGINT       NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    author_name VARCHAR(50)  NOT NULL,
    world       VARCHAR(30),
    content     VARCHAR(300) NOT NULL,
    visibility  VARCHAR(10)  NOT NULL DEFAULT 'visible' CHECK (visibility IN ('visible', 'hidden')),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_guestbook_wedding ON guestbook_entries (wedding_id, id DESC);
