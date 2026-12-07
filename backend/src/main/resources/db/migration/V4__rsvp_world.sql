-- 하객 회신은 캐릭터명(guest_name)과 서버(world)로 받는다. character_name 은 아직 쓴 적이 없어 정리한다.
ALTER TABLE invitation_responses DROP COLUMN character_name;
ALTER TABLE invitation_responses ADD COLUMN world VARCHAR(30);
