-- 1차 핵심 테이블: 계정, 웨딩 프로젝트, 멤버, 청첩장, 회신
-- 템플릿은 코드의 설정 데이터이므로 templates 테이블은 두지 않는다. (사용자 템플릿 공유는 3차)
-- 템플릿·색·글꼴 값의 허용 목록 검증은 서버(InvitationOptions)에서 한다.

CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    nickname      VARCHAR(50)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_users_email ON users (lower(email));

CREATE TABLE weddings (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id            BIGINT       NOT NULL REFERENCES users (id),
    title               VARCHAR(100) NOT NULL,
    groom_character     VARCHAR(50),
    bride_character     VARCHAR(50),
    world               VARCHAR(30),
    ceremony_date       TIMESTAMPTZ,
    ceremony_location   VARCHAR(200),
    status              VARCHAR(20)  NOT NULL DEFAULT 'planning'
                        CHECK (status IN ('planning', 'completed')),
    completed_at        TIMESTAMPTZ,            -- 사진 보관 180일의 기준 시점
    visibility          VARCHAR(20)  NOT NULL DEFAULT 'private'
                        CHECK (visibility IN ('private', 'link', 'public')),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK ((status = 'completed') = (completed_at IS NOT NULL))
);
CREATE INDEX idx_weddings_owner ON weddings (owner_id);

CREATE TABLE wedding_members (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wedding_id  BIGINT      NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES users (id),
    role        VARCHAR(20) NOT NULL CHECK (role IN ('owner', 'partner', 'helper')),
    permission  VARCHAR(20) NOT NULL DEFAULT 'read'
                CHECK (permission IN ('read', 'write', 'manage')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (wedding_id, user_id)
);
CREATE INDEX idx_wedding_members_user ON wedding_members (user_id);

-- 웨딩 하나에 청첩장 하나. 텍스트 입력값은 content(JSON)에 담는다.
CREATE TABLE invitations (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wedding_id     BIGINT       NOT NULL UNIQUE REFERENCES weddings (id) ON DELETE CASCADE,
    slug           VARCHAR(60)  NOT NULL,
    template_id    VARCHAR(30)  NOT NULL,
    theme_preset   VARCHAR(30)  NOT NULL,
    font_choice    VARCHAR(30)  NOT NULL,
    decoration_on  BOOLEAN      NOT NULL DEFAULT TRUE,
    title          VARCHAR(100) NOT NULL,
    introduction   TEXT,
    content        JSONB        NOT NULL DEFAULT '{}'::jsonb,
    visibility     VARCHAR(20)  NOT NULL DEFAULT 'private'
                   CHECK (visibility IN ('private', 'link', 'public')),
    published_at   TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (slug ~ '^[a-z0-9][a-z0-9-]{2,59}$')
);
CREATE UNIQUE INDEX uq_invitations_slug ON invitations (slug);

CREATE TABLE invitation_responses (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    invitation_id     BIGINT      NOT NULL REFERENCES invitations (id) ON DELETE CASCADE,
    guest_name        VARCHAR(50) NOT NULL,
    character_name    VARCHAR(50),
    attendance_status VARCHAR(20) NOT NULL
                      CHECK (attendance_status IN ('attending', 'declined', 'undecided')),
    companion_count   INTEGER     NOT NULL DEFAULT 0 CHECK (companion_count BETWEEN 0 AND 10),
    message           VARCHAR(500),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_invitation_responses_invitation ON invitation_responses (invitation_id);
