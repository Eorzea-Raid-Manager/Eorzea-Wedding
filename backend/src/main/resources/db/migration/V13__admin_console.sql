-- 운영자 화면: 계정 정지와 운영 기록.
ALTER TABLE users ADD COLUMN suspended_at TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN suspend_reason VARCHAR(200);

-- 운영자가 한 조치의 기록. 대상 회원이 지워져도 남도록 외래 키를 걸지 않고, 이메일 같은 개인 정보는 담지 않는다.
CREATE TABLE admin_actions (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    admin_user_id  BIGINT       NOT NULL,
    action         VARCHAR(40)  NOT NULL,
    target_type    VARCHAR(20)  NOT NULL,
    target_id      BIGINT,
    detail         VARCHAR(300),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_admin_actions_recent ON admin_actions (id DESC);
