# Eorzea-Wedding

## 이메일 인증과 비밀번호 재설정

- 가입하면 인증 메일을 보냅니다. 인증하기 전에는 편집은 되지만 청첩장 **공개**와 **멤버 초대**는 `403 email_not_verified`로 막힙니다. (`app.verification.required`, 환경 변수 `APP_VERIFICATION_REQUIRED`)
- `POST /api/auth/verify-email`, `POST /api/users/me/verification/resend`, `POST /api/auth/password-reset/request`(항상 204), `POST /api/auth/password-reset/confirm`
- 링크의 토큰은 원문을 저장하지 않고 SHA-256 해시만 두며, 한 번만 쓸 수 있습니다. (인증 24시간, 재설정 1시간) 재설정하면 모든 기기가 로그아웃됩니다.
- 메일 발송: `app.mail.type` 이 `log`(기본, 내 PC)이면 보내지 않고 백엔드 로그에 링크를 찍고, `resend`(운영)이면 Resend 로 보냅니다. 설정은 `docs/배포.md`.

## 공개 청첩장의 연출

- 주인이 편집 화면의 디자인 탭에서 **첫 화면 연출**(없음·베일·커튼·봉인 편지·금테 액자)과 **스크롤 연출**(없음·떠오르기·은은하게·번갈아·걷어 올리기)을 고릅니다. 값은 `invitations.intro_style`, `motion_style`에 저장하고 서버 허용 목록(`InvitationOptions`)으로 검증합니다. 기본값은 베일·떠오르기입니다. (V14)
- 목록은 프런트 `lib/invitation/effects.ts`와 백엔드 `InvitationOptions`를 함께 고칩니다.
- 첫 화면은 저절로 걷히고(봉인 편지는 하객이 눌러야 열림) 누르거나 Esc·Enter·Space로 바로 걷힙니다. 떠 있는 동안 뒤 화면은 스크롤되지 않습니다. 편집 미리보기에서는 화면 틀 안에서만 재생됩니다.
- 스크롤 연출은 섹션 안의 요소가 차례로 나타나고, 갤러리 사진은 한 장씩 나타나며 살짝 줌아웃됩니다. 풀 커버 사진은 천천히 줌아웃됩니다. 샘플 목록·썸네일에는 적용하지 않습니다.
- 기기에서 '동작 줄이기'를 켠 사람에게는 첫 화면과 스크롤 연출을 모두 건너뜁니다. (`prefers-reduced-motion`)
- 예식 날짜·장소 섹션에 D-day가 나옵니다. 한국 시간의 날짜로 세고, 당일은 D-DAY, 지난 뒤에는 표시하지 않습니다.
- 청첩장 아래의 링크 복사·공유하기 버튼은 기기의 공유 창(`navigator.share`)이 있으면 공유하기도 보여 줍니다.

## 신고와 운영자 화면

- 하객은 로그인 없이 방명록 글과 청첩장을 신고할 수 있습니다. (`POST /api/invitations/{slug}/report`, `.../guestbook/{entryId}/report`, IP·청첩장별 횟수 제한) 신고자의 이름·연락처는 받지 않습니다.
- 운영자는 `ADMIN_EMAILS`에 적힌, 이메일 인증을 마친 계정입니다. `/admin`(`GET /api/admin/reports`, `POST /api/admin/reports/{id}/action`)에서 글 숨기기·삭제, 청첩장 차단·해제, 문제없음 처리를 합니다. 운영자가 아니면 404입니다.
- 차단된 청첩장은 비공개가 되고 주인이 다시 공개하려 하면 `invitation_blocked`(403)로 막힙니다.
- 방명록·참석 응답의 이름·글에는 욕설 필터(`profanity.txt`)가 걸립니다. 걸리면 400 `profanity`.
- 운영자 화면(`/admin`)은 현황·신고·회원·청첩장·기록 탭입니다. 회원 검색, 이용 정지·해제(`suspended_at`), 강제 탈퇴(`AccountService.deleteAccount` 재사용), 청첩장 차단·해제를 하고, 모든 조치는 `admin_actions`에 번호와 사유만 남깁니다. 운영자 계정은 대상이 될 수 없습니다.
- 정지된 계정은 로그인·토큰 갱신이 `account_suspended`(403)로 막히고, 공개·초대도 막힙니다. 정지하면 공개 중인 청첩장이 비공개가 됩니다.
- 방명록 주인은 자기 청첩장의 글을 숨기거나 삭제할 수 있고, 신고가 들어온 글에는 건수가 보입니다.

## Google 로그인

- 브라우저가 `GET /api/auth/google/start?mode=login|signup`으로 들어오면 Google로 보내고(PKCE, state), `GET /api/auth/google/callback`에서 로그인 쿠키를 심고 화면으로 돌려보냅니다. 진행 상태는 10분짜리 HttpOnly 쿠키에 담습니다.
- 새로 가입시키는 것은 가입 화면에서 약관에 동의하고 시작한 경우(`mode=signup&agree=1`)뿐입니다. 로그인 화면에서 온 가입되지 않은 사람은 `no_account`로 돌려보냅니다.
- 같은 이메일의 계정이 있으면 Google이 이메일을 확인해 준(`email_verified`) 경우에만 연결합니다. 이메일 인증을 마치지 않은 기존 계정에 연결할 때는, 미리 만들어 둔 사람이 알고 있을 비밀번호를 지우고 로그인 기록을 폐기합니다.
- 소셜로만 가입한 계정은 `password_hash`가 비어 있습니다. 탈퇴할 때는 비밀번호 대신 가입한 이메일 주소를 입력해 확인합니다.
- `GOOGLE_CLIENT_ID`와 `GOOGLE_CLIENT_SECRET`이 비어 있으면 기능이 꺼지고 버튼이 숨겨집니다. (`GET /api/auth/providers`)
