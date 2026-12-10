-- 언약시트 알림 메일: 받을지 여부(기본 켜짐)와 지원 처리 시각
ALTER TABLE users ADD COLUMN sheet_notify BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE sheet_applications ADD COLUMN decided_at TIMESTAMPTZ;
