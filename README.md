# Eorzea-Wedding

## 이메일 인증과 비밀번호 재설정

- 가입하면 인증 메일을 보냅니다. 인증하기 전에는 편집은 되지만 청첩장 **공개**와 **멤버 초대**는 `403 email_not_verified`로 막힙니다. (`app.verification.required`, 환경 변수 `APP_VERIFICATION_REQUIRED`)
- `POST /api/auth/verify-email`, `POST /api/users/me/verification/resend`, `POST /api/auth/password-reset/request`(항상 204), `POST /api/auth/password-reset/confirm`
- 링크의 토큰은 원문을 저장하지 않고 SHA-256 해시만 두며, 한 번만 쓸 수 있습니다. (인증 24시간, 재설정 1시간) 재설정하면 모든 기기가 로그아웃됩니다.
- 메일 발송: `app.mail.type` 이 `log`(기본, 내 PC)이면 보내지 않고 백엔드 로그에 링크를 찍고, `resend`(운영)이면 Resend 로 보냅니다. 설정은 `docs/배포.md`.

## Google 로그인

- 브라우저가 `GET /api/auth/google/start?mode=login|signup`으로 들어오면 Google로 보내고(PKCE, state), `GET /api/auth/google/callback`에서 로그인 쿠키를 심고 화면으로 돌려보냅니다. 진행 상태는 10분짜리 HttpOnly 쿠키에 담습니다.
- 새로 가입시키는 것은 가입 화면에서 약관에 동의하고 시작한 경우(`mode=signup&agree=1`)뿐입니다. 로그인 화면에서 온 가입되지 않은 사람은 `no_account`로 돌려보냅니다.
- 같은 이메일의 계정이 있으면 Google이 이메일을 확인해 준(`email_verified`) 경우에만 연결합니다. 이메일 인증을 마치지 않은 기존 계정에 연결할 때는, 미리 만들어 둔 사람이 알고 있을 비밀번호를 지우고 로그인 기록을 폐기합니다.
- 소셜로만 가입한 계정은 `password_hash`가 비어 있습니다. 탈퇴할 때는 비밀번호 대신 가입한 이메일 주소를 입력해 확인합니다.
- `GOOGLE_CLIENT_ID`와 `GOOGLE_CLIENT_SECRET`이 비어 있으면 기능이 꺼지고 버튼이 숨겨집니다. (`GET /api/auth/providers`)
