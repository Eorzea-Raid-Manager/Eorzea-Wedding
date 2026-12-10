-- 언약시트: 예식 파트너·동료를 찾는 모집글. 모집글은 익명이고 캐릭터명과 오픈카톡 링크는 수락된 지원자에게만 보인다.
-- 회원이 탈퇴하면 그 회원의 모집글과 지원서, 신고가 함께 지워진다.

CREATE TABLE sheets (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id         BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status           VARCHAR(12)   NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'contacting', 'closed')),
    published        BOOLEAN       NOT NULL DEFAULT FALSE,
    hidden           BOOLEAN       NOT NULL DEFAULT FALSE,   -- 운영자가 숨긴 글
    character_name   VARCHAR(40),
    kakao_url        VARCHAR(300),
    adult_confirmed  BOOLEAN       NOT NULL DEFAULT FALSE,
    content          TEXT          NOT NULL DEFAULT '{}',    -- 항목 값(JSON). 항목 정의는 서버 코드(SheetSchema)에 있다.
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_sheets_owner ON sheets (owner_id);
CREATE INDEX idx_sheets_listing ON sheets (published, hidden, status, id DESC);

CREATE TABLE sheet_applications (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sheet_id        BIGINT        NOT NULL REFERENCES sheets (id) ON DELETE CASCADE,
    applicant_id    BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    character_name  VARCHAR(40)   NOT NULL,                  -- 수락되기 전에는 모집자에게 보이지 않는다.
    message         VARCHAR(500),
    status          VARCHAR(10)   NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'accepted', 'declined')),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (sheet_id, applicant_id)
);
CREATE INDEX idx_sheet_applications_applicant ON sheet_applications (applicant_id);

CREATE TABLE sheet_reports (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sheet_id     BIGINT       NOT NULL REFERENCES sheets (id) ON DELETE CASCADE,
    reporter_id  BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason       VARCHAR(20)  NOT NULL,
    detail       VARCHAR(300),
    status       VARCHAR(10)  NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'resolved')),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at  TIMESTAMPTZ,
    UNIQUE (sheet_id, reporter_id)
);
CREATE INDEX idx_sheet_reports_status ON sheet_reports (status, id DESC);
