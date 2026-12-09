-- 소셜 로그인. 소셜로만 가입한 계정은 비밀번호가 없으므로 password_hash 를 비울 수 있게 한다.
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

-- 계정에 연결된 외부 로그인. (제공자, 제공자가 주는 고유 번호)로 같은 사람을 알아본다.
CREATE TABLE user_identities (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider    VARCHAR(20)  NOT NULL,
    subject     VARCHAR(255) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_identity_provider_subject UNIQUE (provider, subject)
);
CREATE INDEX idx_user_identities_user ON user_identities (user_id);
