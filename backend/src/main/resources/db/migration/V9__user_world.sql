-- 닉네임 옆에 보여 줄 서버(월드). 게임 안 표기처럼 '닉네임@서버'로 쓴다. 입력은 선택이다.
ALTER TABLE users ADD COLUMN world VARCHAR(30);
