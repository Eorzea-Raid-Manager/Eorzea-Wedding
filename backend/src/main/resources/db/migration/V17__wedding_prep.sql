-- 결혼 준비 도구: 체크리스트.
-- 웨딩이 지워지면 함께 지워진다.

CREATE TABLE checklist_items (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wedding_id BIGINT       NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    title      VARCHAR(100) NOT NULL,
    due_date   DATE,
    done_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_checklist_items_wedding ON checklist_items (wedding_id);
