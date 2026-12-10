-- 공지(점검, 업데이트, 일반 공지). 운영자만 쓰고, 누구나 읽는다.
CREATE TABLE notices (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind        VARCHAR(12)   NOT NULL CHECK (kind IN ('notice', 'update', 'maintenance')),
    title       VARCHAR(100)  NOT NULL,
    body        VARCHAR(5000) NOT NULL,
    pinned      BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_notices_listing ON notices (pinned DESC, id DESC);
