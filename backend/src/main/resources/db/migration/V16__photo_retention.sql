-- 예식 완료 후 180일이 지나 사진을 지운 시각. 비어 있으면 아직 지우지 않았다.
ALTER TABLE weddings ADD COLUMN photos_purged_at TIMESTAMPTZ;
CREATE INDEX idx_weddings_retention ON weddings (completed_at) WHERE status = 'completed' AND photos_purged_at IS NULL;
