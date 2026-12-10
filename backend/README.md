# EORZEA WEDDING backend

Java 21, Spring Boot 3.5, Gradle.

## 실행 (IntelliJ)
1. DB 실행: `backend` 폴더에서 `docker compose up -d` (PostgreSQL 16, 포트 5432)
2. `backend` 폴더를 Gradle 프로젝트로 열기
3. `EorzeaWeddingApplication` 실행 (기본 프로필 `local`, 포트 8080)
4. 확인: `GET http://localhost:8080/actuator/health`, `GET http://localhost:8080/api/invitation/options`

## 테스트
`./gradlew test` 또는 IntelliJ에서 `InvitationOptionsControllerTest` 실행

## 규칙
- 허용 목록(`InvitationOptions`)은 프론트엔드 `templates.ts`, `presets.ts`와 같은 값을 유지한다.
- 비밀 값은 저장소에 넣지 않는다. `.env`, 키 파일은 `.gitignore`로 제외된다.

## DB
- 마이그레이션은 Flyway로 관리한다: `src/main/resources/db/migration/V{번호}__{설명}.sql`
- 한 번 적용된 마이그레이션 파일은 고치지 않고 새 번호로 추가한다.
- 운영은 환경 변수 `DB_URL`, `DB_USER`, `DB_PASSWORD`로 연결한다. (Cloud SQL)
- 테스트 프로필(`test`)은 Docker 없이 메모리 DB(H2)로 실행된다. 스키마는 엔티티로 만들고 Flyway는 끈다.
- `ddl-auto: validate`라서 엔티티와 Flyway 스키마가 다르면 서버가 시작할 때 오류가 난다.

## 인증 (JWT + HttpOnly 쿠키)
- `POST /api/auth/register` 가입, `POST /api/auth/login` 로그인, `POST /api/auth/refresh` 갱신, `POST /api/auth/logout` 로그아웃, `GET /api/users/me` 내 정보
- 로그인하면 쿠키 두 개가 내려온다. `access_token`(15분, 경로 `/`), `refresh_token`(14일, 경로 `/api/auth`). 둘 다 HttpOnly, SameSite=Lax이고 운영에서는 Secure다.
- 갱신 토큰은 DB에 SHA-256 해시로만 저장하고 한 번만 쓸 수 있다. 이미 쓴 토큰이 다시 오면 그 사용자의 모든 갱신 토큰을 폐기한다.
- 프론트엔드는 `/api/*`를 같은 출처로 프록시해서 호출한다. (Next.js rewrites) 서로 다른 도메인에서 직접 호출하면 쿠키가 막힌다.
- 환경 변수: `JWT_SECRET`(32바이트 이상, 운영 필수), `DB_URL`, `DB_USER`, `DB_PASSWORD`

## 웨딩 프로젝트와 청첩장

- `POST /api/weddings` 생성(사용자당 5개까지), `GET /api/weddings` 내 목록, `GET/PATCH/DELETE /api/weddings/{id}`, `POST /api/weddings/{id}/complete`, `POST /api/weddings/{id}/reopen`
- `PUT /api/weddings/{id}/invitation` 청첩장 저장(없으면 만들고 있으면 바꿈), `GET` 조회, `POST .../invitation/publish`(`link` 또는 `public`), `POST .../invitation/unpublish`
- `GET /api/invitations/{slug}` 하객용 공개 조회. 로그인이 필요 없고, 비공개 청첩장은 404다.
- 멤버가 아닌 사람에게는 웨딩이 없는 것처럼 404를 돌려준다. 권한이 모자라면 403이다.
- 템플릿, 색 프리셋, 글꼴은 서버의 허용 목록으로 다시 검증한다. 공개 중에는 주소(slug)를 바꿀 수 없다.

## 사진 업로드

- `POST /api/weddings/{id}/images` (multipart, 필드 이름 `file`) 업로드. 응답의 `url`(`/api/images/{key}`)을 청첩장 `content.coverImage`, `content.photos`에 넣어 저장한다.
- `DELETE /api/weddings/{id}/images/{key}` 삭제, `GET /api/images/{key}` 공개 조회(하객용, 키는 무작위라 주소를 알아야 볼 수 있다).
- JPG, PNG, WebP만 받고 파일 내용으로 형식을 판단한다. 장당 10MB, 웨딩마다 40장까지이며 청첩장에는 20장까지 넣을 수 있다.
- 청첩장을 저장할 때 쓰지 않는 사진은 지운다. 다른 웨딩에 올린 사진 주소는 넣을 수 없다.
- 파일은 `app.storage.local-dir`(기본 `./uploads`)에 저장한다. **Cloud Run 디스크는 임시이므로 배포 전에 Cloud Storage 구현(`ImageStorage`)으로 바꿔야 한다.**

## 참석 회신 (RSVP)

- `POST /api/invitations/{slug}/responses` 하객이 로그인 없이 보내는 회신 (캐릭터명, 서버, 참석/불참/미정, 동행 인원, 전달 사항). 공개 중인 청첩장에만 보낼 수 있다.
- `GET /api/weddings/{id}/responses` 회신 목록과 집계(참석 인원은 동행 포함), `GET .../responses.csv` CSV 내려받기, `DELETE .../responses/{responseId}` 삭제.
- 스팸 방지: 같은 IP가 같은 청첩장에 10분에 5번까지(`app.rsvp.*`), 청첩장마다 500건까지. 횟수는 서버 한 대의 메모리로만 세므로 인스턴스가 여러 개이면 각각 센다. 더 강한 방어(캡차, 신고)는 확인 필요 항목으로 남겨 둔다.
- CSV는 엑셀에서 수식으로 읽히지 않도록 `=`, `+`, `-`, `@`로 시작하는 값 앞에 `'`를 붙인다.

## 방명록

- `POST /api/invitations/{slug}/guestbook` 하객이 로그인 없이 남기는 글 (캐릭터명, 서버, 내용 300자). `GET /api/invitations/{slug}/guestbook` 공개 목록(숨긴 글 제외, 최근 50개). 공개 중인 청첩장에만 쓸 수 있다.
- `GET /api/weddings/{id}/guestbook` 주인용 목록(숨긴 글 포함), `PATCH .../guestbook/{entryId}` 숨기기/다시 보이기(`visible`/`hidden`), `DELETE .../guestbook/{entryId}` 삭제.
- 스팸 방지는 회신과 같은 방식이다. 같은 IP가 같은 청첩장에 10분에 5번까지, 웨딩마다 300건까지. 신고 기능은 아직 없다.

## 공동 편집자 초대
- 웨딩을 만든 사람(`manage`)만 초대할 수 있다. `POST /api/weddings/{id}/invites` 에 역할(`partner`/`helper`)과 권한(`read`/`write`)을 보내면 링크용 토큰을 **한 번만** 돌려준다. DB 에는 SHA-256 해시만 저장한다.
- 링크는 한 사람만 쓸 수 있고 `app.invite.ttl`(기본 7일)이 지나면 쓸 수 없다. `GET /api/weddings/{id}/invites` 로 아직 쓰지 않은 초대를 보고 `DELETE .../invites/{inviteId}` 로 취소한다.
- 받은 사람은 로그인한 뒤 `GET /api/invites/{token}` 으로 미리 보기, `POST /api/invites/{token}/accept` 로 합류한다. 이미 멤버이면 링크를 쓰지 않고 그대로 둔다.
- `GET /api/weddings/{id}/members` 멤버 목록, `PATCH .../members/{userId}` 권한 변경(`read`/`write`), `DELETE .../members/{userId}` 내보내기 또는(자기 자신이면) 나가기. 만든 사람은 바꾸거나 나갈 수 없다.
- 웨딩 하나에 최대 5명이고, 쓰지 않은 초대도 자리를 차지한다. 웨딩 삭제는 만든 사람만 할 수 있다.

## 사진 저장소 (Cloud Storage)
- `app.storage.type` 으로 고른다. `local`(기본)은 내 PC 의 `./uploads`, `gcs` 는 Cloud Storage 이다. 운영 프로필(`prod`)은 `gcs` 로 고정되어 있고, Cloud Run 의 디스크는 재시작하면 사라지므로 `local` 을 쓰면 안 된다.
- `gcs` 일 때는 환경 변수 `GCS_BUCKET` 에 버킷 이름이 꼭 있어야 하고, 없으면 서버가 시작하지 않는다. 객체는 `images/{키}` 로 저장한다.
- 인증은 키 파일 없이 실행 환경의 서비스 계정(Application Default Credentials)을 쓴다. 버킷은 비공개이고, 사진은 `/api/images/{key}` 를 거쳐서만 보인다.
- 준비 절차 (한 번만):
  1. 버킷 만들기: `gcloud storage buckets create gs://버킷이름 --location=asia-northeast3 --uniform-bucket-level-access --public-access-prevention`
  2. Cloud Run 서비스 계정에 권한 주기: `gcloud storage buckets add-iam-policy-binding gs://버킷이름 --member=serviceAccount:서비스계정 --role=roles/storage.objectUser`
  3. Cloud Run 환경 변수에 `GCS_BUCKET=버킷이름` 추가
- 내 PC 에서 진짜 버킷으로 시험하려면 `gcloud auth application-default login` 을 한 뒤 환경 변수 `APP_STORAGE_TYPE=gcs`, `GCS_BUCKET=버킷이름` 을 주고 실행한다.
- `GcsImageStorageTest` 는 실제 버킷 없이 클라이언트를 흉내 내어 이름 규칙과 오류 처리만 확인한다. 실제 버킷과의 연결은 위 방법으로 한 번 확인해야 한다.
- 아직 없는 것: 예식 후 180일이 지난 사진의 자동 삭제 (기획서의 보관 기간). 기획서대로 매일 실행하는 배치 작업으로 따로 만들어야 한다. (버킷 수명 주기 규칙은 생성일 기준이라 예식 완료일과 맞지 않는다.)

## 로그인·가입 횟수 제한

같은 접속자가 비밀번호를 계속 틀리면 잠시 막습니다. 서버 메모리로만 세므로 서버를 재시작하면 초기화되고, 서버가 여러 대면 대수만큼 한도가 늘어납니다.

| 설정 | 기본값 | 의미 |
|---|---|---|
| `app.throttle.window` | 10m | 횟수를 세는 시간 |
| `app.throttle.login-per-pair` | 5 | 같은 IP + 같은 이메일 실패 한도 |
| `app.throttle.login-per-email` | 15 | 같은 이메일 실패 한도 (IP가 바뀌어도) |
| `app.throttle.login-per-ip` | 30 | 같은 IP 실패 한도 |
| `app.throttle.register-per-ip` | 10 | 같은 IP 가입 시도 한도 |

한도를 넘으면 `429 too_many_attempts`를 돌려줍니다. 없는 이메일로 시도해도 횟수에 들어갑니다.

## 요청 로그와 요청 ID

- 요청마다 `X-Request-Id`를 응답 헤더에 붙이고, 로그에 `requestId`로 남깁니다. 요청이 헤더로 값을 보내면 그대로 이어 씁니다.
- 한 요청에 한 줄(`메서드 경로 상태 ms`)을 INFO로 남깁니다. `/actuator/health`는 제외하고, 초대 토큰(`/api/invites/*`)과 사진 키(`/api/images/*`)는 경로에서 가립니다.
- `prod` 프로필은 요청 번호(`requestId`)를 넣은 평문 로그로 출력합니다. (Spring Boot 3.5.0은 `gcp` 구조화 형식을 지원하지 않음)

## 접속자 IP 설정

`app.client-ip.trusted-entries`는 `X-Forwarded-For`에서 **오른쪽 몇 번째 값을 접속자로 볼지**입니다.

- `0`(기본): 헤더를 쓰지 않고 연결 주소를 씁니다. 로컬 개발용입니다.
- 1 이상: 오른쪽에서 그 번째 값을 씁니다. 값이 없거나 형식이 이상하면 연결 주소로 돌아갑니다.
- 환경변수로는 `APP_CLIENTIP_TRUSTEDENTRIES`입니다. 배포 후 맞는 값을 찾는 방법은 `docs/배포.md` 5번을 보세요.

## 회원 탈퇴와 약관 동의

- `POST /api/users/me/withdraw` `{"password": "..."}`: 비밀번호를 다시 확인한 뒤 탈퇴합니다. 성공하면 204와 함께 로그인 쿠키를 지웁니다.
  - 내가 만든 웨딩은 청첩장, 회신, 방명록, 사진 파일까지 모두 삭제합니다.
  - 함께 편집 중인 멤버가 있는 웨딩이 있으면 `409 shared_wedding`으로 막습니다. 멤버를 내보내거나 웨딩을 삭제해야 합니다.
  - 다른 사람의 웨딩에 참여만 한 경우 내 멤버 기록만 지우고, 내가 올린 사진은 남기되 올린 사람 표시만 비웁니다. (V7)
  - 비밀번호를 연속으로 틀리면 `429`로 잠시 막습니다. (`app.throttle.login-per-pair` 기준)
- 가입할 때 `agreedToTerms: true`가 있어야 합니다. 동의한 시각과 약관 판은 `users.terms_agreed_at`, `users.terms_version`에 남깁니다. (V8)
- 약관·방침 내용을 바꾸면 `AuthService.TERMS_VERSION`과 프론트 `src/lib/legal.ts`의 날짜를 함께 바꿉니다.

## 닉네임@서버

- 가입할 때 `world`(서버, 선택, 30자 이하)를 받아 `users.world`에 저장합니다. (V9)
- `GET /api/users/me`와 로그인 응답에 `world`가 들어갑니다. `PATCH /api/users/me` `{"nickname","world"}`로 바꿀 수 있고, 서버는 비워 둘 수 있습니다.
- 멤버 목록과 초대 미리보기의 이름은 서버가 있으면 `닉네임@서버`로 내려갑니다. (`User.displayName()`)
