-- 가입할 때 이용약관과 개인정보 처리방침에 동의한 시각과 판(版). 이미 있는 계정은 값이 비어 있다.
ALTER TABLE users ADD COLUMN terms_agreed_at TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN terms_version   VARCHAR(20);
