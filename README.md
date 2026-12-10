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
- 배경음악 5곡(오케스트라·어쿠스틱 포크·피아노·앰비언트·왈츠)은 `frontend/public/music/{id}.mp3`(약 11MB, 96kbps)이고 Suno로 만든 곡입니다. 주인이 디자인 탭에서 곡을 듣고 고르면 `invitations.music_track`에 저장하고(V15, 기본 없음) 서버 허용 목록으로 검증합니다. 목록은 `effects.ts`와 `InvitationOptions.MUSIC_TRACKS`를 함께 고칩니다.
- 음악은 하객이 첫 화면을 누르는 순간 시작하고(브라우저 자동 재생 제한), 오른쪽 아래 버튼으로 끌 수 있습니다. 켜질 때 곡 이름·한 줄 소개·'AI로 만든 음악' 표시가 잠깐 나옵니다. 첫 화면이 없거나 '동작 줄이기'인 경우에는 버튼을 눌러야 재생됩니다.
- 음악이 나오는 동안 버튼 옆에 '소리' 조절 막대가 나타납니다(하객이 직접 조절, 방문 간 기억하지 않음). 아이폰 사파리처럼 페이지가 소리 크기를 바꿀 수 없는 기기에서는 막대를 숨깁니다.
- 예식 날짜·장소 섹션에 D-day가 나옵니다. 한국 시간의 날짜로 세고, 당일은 D-DAY, 지난 뒤에는 표시하지 않습니다.
- 청첩장 아래의 링크 복사·공유하기 버튼은 기기의 공유 창(`navigator.share`)이 있으면 공유하기도 보여 줍니다.

## 예식 완료와 사진 삭제

- 예식 준비 화면(`/weddings/{id}/prepare`, 내 청첩장의 '준비')에 체크리스트가 있습니다(V17 `checklist_items`). 기본 항목을 불러오거나 직접 적고 기한과 완료를 표시합니다(최대 100개). 하객 명단과 좌석 배치는 만들지 않습니다. 회신 확인 화면에서 참석·불참·미정으로 걸러 봅니다.
- 내 청첩장 목록에서 관리 권한이 있는 사람이 **예식 완료 처리**를 하면 `completed_at`이 기록되고, 그날부터 180일(`PhotoRetention.DAYS`, 처리방침·약관과 같은 값) 뒤에 올린 사진과 받은 회신이 삭제됩니다. 처리 전에 화면에서 이를 알리고, 처리 후에는 삭제 예정일·남은 날짜·사진 내려받기를 보여 줍니다. 완료 되돌리기를 하면 기간이 초기화됩니다.
- 삭제 대상: 사진 파일과 `invitation_images` 기록, 청첩장 안의 사진 주소(커버·갤러리·사진 위치). 하객 화면에는 사진 대신 템플릿 기본 그림이 보입니다. 하객이 보낸 회신(`invitation_responses`)도 같은 때에 지웁니다. 청첩장 글, 체크리스트, 방명록, 웨딩 자체는 남습니다. 삭제한 시각은 `weddings.photos_purged_at`(V16)입니다.
- 삭제는 `POST /api/internal/retention/purge`가 합니다. 헤더 `X-Cron-Secret`이 환경 변수 `CRON_SECRET`과 같을 때만 실행하고, 비어 있거나 틀리면 404입니다. Cloud Run은 접속이 없으면 서버가 꺼져 내부 스케줄러가 돌지 않으므로 Cloud Scheduler가 하루에 한 번 호출합니다. (`docs/배포.md`)
- 알림 메일: `POST /api/internal/notify/reports`(운영자에게 처리 대기 신고 건수), `POST /api/internal/notify/responses`(주인에게 최근 24시간 새 회신 건수), `POST /api/internal/notify/sheets`(언약시트 새 지원·수락 건수, 저장한 검색 조건에 맞는 새 모집글 건수)도 같은 비밀 값으로 하루 한 번 호출합니다. 메일에는 건수와 주소만 담고 하객 이름은 담지 않습니다. 회신 알림은 `users.reply_notify`(V19)로 끌 수 있습니다.
- 강제 탈퇴한 이메일은 SHA-256 해시만 `banned_emails`(V18)에 두어 재가입을 막고, 운영자 화면에서 풀 수 있습니다.
- 촬영 장소: `/spots`(로그인 없이 보는 목록, 확장팩·유형 필터와 검색). 데이터는 `frontend/src/lib/spots/data.ts`의 고정 목록이며 DB·서버 저장은 없습니다. 공개 자료를 모아 한국 서비스 지명으로 맞춘 후보라 게임에서 직접 확인한 뒤 고쳐 쓰세요.
- 주인용 요약은 `GET /api/weddings/{id}/dashboard`(회신·체크리스트·방명록 개수, 방문 수는 모으지 않음), 운영자 개요에는 최근 24시간 새 신고가 더해졌습니다.
- 웨딩마다 따로 처리해 한 곳의 실패가 다른 곳을 막지 않으며, 결과는 `{purged, failed}`로 돌려주고 로그에도 남깁니다.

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
