-- 청첩장 배경음악. 허용 목록은 InvitationOptions.MUSIC_TRACKS ('none'이면 음악 없음).
ALTER TABLE invitations ADD COLUMN music_track VARCHAR(20) NOT NULL DEFAULT 'none';
