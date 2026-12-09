-- 공동 편집자 초대 링크. 토큰 원문은 저장하지 않고 SHA-256 해시만 둔다.
-- 한 번 쓰면 끝나는 링크이고, 만료 시각이 지나면 쓸 수 없다.
CREATE TABLE wedding_invites (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wedding_id  BIGINT      NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    role        VARCHAR(20) NOT NULL CHECK (role IN ('partner', 'helper')),
    permission  VARCHAR(20) NOT NULL CHECK (permission IN ('read', 'write')),
    created_by  BIGINT      NOT NULL REFERENCES users (id),
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,
    used_by     BIGINT REFERENCES users (id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_wedding_invites_wedding ON wedding_invites (wedding_id);
