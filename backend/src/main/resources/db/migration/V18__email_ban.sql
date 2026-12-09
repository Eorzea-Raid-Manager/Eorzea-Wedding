-- 운영자가 강제 탈퇴시킨 이메일의 재가입을 막는다.
-- 이메일 원문은 보관하지 않고, 소문자로 바꾼 이메일의 SHA-256 해시만 둔다.
CREATE TABLE banned_emails (
    email_hash VARCHAR(64) PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
