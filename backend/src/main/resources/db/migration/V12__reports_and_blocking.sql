-- 하객의 신고(방명록 글, 청첩장)와 운영자의 청첩장 차단.
CREATE TABLE reports (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wedding_id   BIGINT       NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    kind         VARCHAR(20)  NOT NULL CHECK (kind IN ('guestbook', 'invitation')),
    target_id    BIGINT,                                  -- 방명록 글 번호. 청첩장 신고는 비어 있다.
    reason       VARCHAR(20)  NOT NULL CHECK (reason IN ('spam', 'abuse', 'privacy', 'other')),
    detail       VARCHAR(300),
    status       VARCHAR(10)  NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'resolved')),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at  TIMESTAMPTZ
);
CREATE INDEX idx_reports_status ON reports (status, id DESC);
CREATE INDEX idx_reports_wedding ON reports (wedding_id, kind, target_id);

-- 운영자가 차단한 청첩장은 주인이 다시 공개하지 못한다.
ALTER TABLE invitations ADD COLUMN blocked_at TIMESTAMPTZ;
