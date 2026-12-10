-- 언약시트: 끌어올리기, 올린 시각, 사용자 차단, 저장한 검색 조건.
ALTER TABLE sheets ADD COLUMN bumped_at TIMESTAMPTZ;
ALTER TABLE sheets ADD COLUMN published_at TIMESTAMPTZ;
UPDATE sheets SET published_at = updated_at WHERE published;

-- 차단은 상대가 누구인지 모르는 채로도 건다(지원서·모집글 기준). 차단하면 서로의 모집글이 보이지 않고 지원도 못 한다.
CREATE TABLE sheet_blocks (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    blocker_id  BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    blocked_id  BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (blocker_id, blocked_id)
);
CREATE INDEX idx_sheet_blocks_blocked ON sheet_blocks (blocked_id);

-- 저장한 검색 조건. query 는 목록 검색과 같은 형식(world=tonberry&times=weekend,late)이다.
CREATE TABLE sheet_saved_searches (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name        VARCHAR(30)  NOT NULL,
    query       VARCHAR(500) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_sheet_saved_searches_user ON sheet_saved_searches (user_id);
