-- 회원 탈퇴 지원. 탈퇴한 사람이 올렸거나 만든 기록이 다른 사람의 웨딩에 남아 있어도 계정을 지울 수 있게,
-- 사용자를 가리키는 값을 비우는(SET NULL) 방식으로 바꾼다. 사진과 초대 기록 자체는 그대로 둔다.
ALTER TABLE invitation_images ALTER COLUMN uploader_id DROP NOT NULL;
ALTER TABLE invitation_images DROP CONSTRAINT IF EXISTS invitation_images_uploader_id_fkey;
ALTER TABLE invitation_images
    ADD CONSTRAINT invitation_images_uploader_id_fkey FOREIGN KEY (uploader_id) REFERENCES users (id) ON DELETE SET NULL;

ALTER TABLE wedding_invites ALTER COLUMN created_by DROP NOT NULL;
ALTER TABLE wedding_invites DROP CONSTRAINT IF EXISTS wedding_invites_created_by_fkey;
ALTER TABLE wedding_invites
    ADD CONSTRAINT wedding_invites_created_by_fkey FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL;

ALTER TABLE wedding_invites DROP CONSTRAINT IF EXISTS wedding_invites_used_by_fkey;
ALTER TABLE wedding_invites
    ADD CONSTRAINT wedding_invites_used_by_fkey FOREIGN KEY (used_by) REFERENCES users (id) ON DELETE SET NULL;

-- 웨딩 멤버 기록은 계정과 함께 지운다.
ALTER TABLE wedding_members DROP CONSTRAINT IF EXISTS wedding_members_user_id_fkey;
ALTER TABLE wedding_members
    ADD CONSTRAINT wedding_members_user_id_fkey FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;
