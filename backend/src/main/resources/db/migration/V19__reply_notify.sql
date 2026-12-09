-- 새 회신이 오면 청첩장 주인에게 하루 한 번 요약 메일을 보낸다. 끌 수 있고, 기본은 켜 둔다.
ALTER TABLE users ADD COLUMN reply_notify BOOLEAN NOT NULL DEFAULT TRUE;
