-- 청첩장의 연출: 첫 화면(인트로)과 스크롤할 때 섹션이 나타나는 방식. 허용 목록은 InvitationOptions.
ALTER TABLE invitations ADD COLUMN intro_style VARCHAR(20) NOT NULL DEFAULT 'veil';
ALTER TABLE invitations ADD COLUMN motion_style VARCHAR(20) NOT NULL DEFAULT 'rise';
