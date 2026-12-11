-- 언약시트 사진마다 글쓴이가 고른 보여 줄 위치(0~100)와 확대(100~300).
-- 기본값(가운데, 1배)이면 예전과 똑같이 보인다.
ALTER TABLE sheet_photos
    ADD COLUMN focus_x INTEGER NOT NULL DEFAULT 50 CHECK (focus_x BETWEEN 0 AND 100),
    ADD COLUMN focus_y INTEGER NOT NULL DEFAULT 50 CHECK (focus_y BETWEEN 0 AND 100),
    ADD COLUMN zoom    INTEGER NOT NULL DEFAULT 100 CHECK (zoom BETWEEN 100 AND 300);
