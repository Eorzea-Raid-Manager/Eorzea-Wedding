-- 사이트 문의. 로그인 없이도 보낼 수 있어 user_id 는 비어 있을 수 있고, 답변을 받을 이메일을 함께 받는다.
-- 처리가 끝난 문의는 1년 뒤 서버가 지운다. 회원이 탈퇴하면 그 회원의 문의도 지워진다.
CREATE TABLE inquiries (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT       REFERENCES users (id) ON DELETE CASCADE,
    email         VARCHAR(254) NOT NULL,
    category      VARCHAR(10)  NOT NULL CHECK (category IN ('use', 'bug', 'account', 'rights', 'other')),
    subject       VARCHAR(100) NOT NULL,
    status        VARCHAR(10)  NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'answered', 'done')),
    admin_note    VARCHAR(500),                  -- 운영자만 보는 메모
    access_token  VARCHAR(64)  NOT NULL UNIQUE,  -- 로그인 없이 답변을 볼 때 쓰는 주소의 비밀 값
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at   TIMESTAMPTZ
);
CREATE INDEX idx_inquiries_status ON inquiries (status, id DESC);
CREATE INDEX idx_inquiries_user ON inquiries (user_id);

CREATE TABLE inquiry_messages (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    inquiry_id  BIGINT        NOT NULL REFERENCES inquiries (id) ON DELETE CASCADE,
    sender      VARCHAR(5)    NOT NULL CHECK (sender IN ('user', 'admin')),
    body        VARCHAR(2000) NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_inquiry_messages_inquiry ON inquiry_messages (inquiry_id, id);
