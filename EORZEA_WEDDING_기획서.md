# EORZEA WEDDING 기획서

## 1. 개요

- **서비스명:** EORZEA WEDDING
- **형태:** FFXIV 팬메이드 웨딩 웹 플랫폼
- **목표:** 언약식 준비의 핵심인 청첩장 제작과 하객 회신을 한곳에서 처리한다.
- **차별점:** 게임 분위기를 살린 청첩장 템플릿 시스템
- **제외 원칙:** 게임 내 진행 기능, 아이템과 길 거래, 실제 게임 화면과의 자동 연동은 하지 않는다.

## 2. 사용자 유형

| 유형 | 주요 기능 |
|---|---|
| 커플 | 프로젝트 생성, 청첩장 제작, 하객 관리, 좌석 배치, 일정과 체크리스트, 사진, 방명록, 퀴즈와 이벤트 관리 |
| 일반 회원 | 템플릿 탐색, 공개 청첩장 열람, 방명록 작성, 커뮤니티 이용 |
| 하객 | 로그인 없이 청첩장 열람, 참석 여부 회신, 방명록 작성, 퀴즈 참여 |

커플 두 명은 같은 관리 권한을 가지며, 프로젝트 소유권 변경만 따로 설정한다.

## 3. 단계별 범위

### 3.1 1차 (출시 범위)

| 기능 | 설명 |
|---|---|
| 계정과 프로젝트 | 커플 계정, 웨딩 프로젝트 생성, 상대방 초대 |
| 디지털 청첩장 | 템플릿 3종, 모바일 화면, 공개 링크, 공개 범위 설정 |
| 참석 회신 | 참석, 불참, 미정 회신과 집계, CSV 내보내기 |
| 하객 명단 | 등록, 검색, 상태 관리 |
| 좌석 배치 | 테이블별 명단 배정 (드래그 앤 드롭은 2차 이후) |
| 일정과 체크리스트 | 기본 템플릿, 담당자, 마감일, 완료 체크 |
| 사진 갤러리 | 업로드, 앨범 분류, 공개 범위 옵션, 보관 정책 적용 |
| 방명록 | 작성, 삭제, 부적절한 글 숨김, 신고 |
| 신고 처리 (최소) | 신고 목록 조회와 숨김 처리만 제공. 운영자 전용 단순 화면 |

### 3.2 2차

| 기능 | 설명 |
|---|---|
| 웨딩 퀴즈 | 커플 관련 객관식, OX, 주관식 문제. 정답 공개와 점수 집계 |
| 이벤트 관리 | 이벤트 생성, 참여 기간 설정, 문제 등록, 참여자 확인, 결과 발표 |
| 좌석 배치 고도화 | 드래그 앤 드롭 배치도 (선택 기능) |

### 3.3 3차

| 기능 | 설명 |
|---|---|
| 웨딩 노하우 | 운영자가 작성하는 가이드 글. 사용자 게시는 이후에 검토 |
| 커뮤니티 | 자유 게시판 1개. 게시글, 댓글, 좋아요, 북마크, 검색, 카테고리 필터 |
| 템플릿 공유 | 사용자가 만든 템플릿을 공개하고 복사하는 기능 (커뮤니티와 함께 검토) |

### 3.4 보류

- **언약자 구하는 게시판:** 연락처 노출과 안전 문제가 커서 보류한다. 재검토 시 로그인 필수, 게임 외 개인정보 노출 금지, 서비스 내 쪽지만 허용, 신고와 차단 기능을 전제로 한다.

### 3.5 제외

- 식순 편집, 사회자 대본, 매크로, 채팅 길이 분할
- 웨딩 노하우에 대한 사용자 직접 게시 (운영 방식이 정해진 뒤 검토)
- 이상형 월드컵 (필요 시 2차 이후 재검토)
- 축하 선물 기록 (게임 아이템과 엮이는 영역)
- 관리자 페이지 (신고 처리 최소 화면만 1차에 포함)

## 4. 청첩장 시스템 (핵심)

### 4.1 구조

템플릿은 화면 코드가 아니라 **설정 데이터**로 관리한다. 렌더러는 하나만 둔다.

- **레이아웃:** 블록의 순서와 배치 (커버, 소개, 날짜와 장소, 갤러리, 참석 회신, 방명록)
- **테마 토큰:** 배경색, 강조색, 글꼴 조합, 장식 세트, 여백 크기

### 4.2 초기 템플릿 (1차)

샘플 10종으로 시작한다. 모두 같은 렌더러를 쓰고, 설정 값(블록 구성, 커버 방식, 갤러리 배치, 장식 세트, 정렬, 기본 색·글꼴)만 다르다.

| ID | 이름 | 분위기 | 사진 | 기본 색 |
|---|---|---|---|---|
| `classic` | 클래식 | 정돈된 중앙 정렬, 프레임 장식 | 사용 | champagne |
| `minimal` | 미니멀 | 여백 중심, 왼쪽 정렬, 선 장식 | 사용 | mono |
| `letter` | 레터 | 편지지 질감 | 사용 | beige |
| `photo` | 포토 | 사진 중심, 전면 커버, 세로 갤러리 | 사용 | champagne |
| `spring` | 스프링 | 자연·계절, 전면 커버, 가로 갤러리 | 사용 | rose |
| `forest` | 포레스트 | 자연, 종이 질감, 왼쪽 정렬 | 사용 | sage |
| `night` | 나이트 | 어두운 톤, 모서리 장식 | 사용 | charcoal |
| `typo-note` | 타이포 노트 | 사진 없는 글자 중심 | 없음 | mono |
| `typo-gold` | 타이포 골드 | 사진 없는 글자 중심, 구분선 장식 | 없음 | champagne |
| `midnight-typo` | 미드나이트 타이포 | 사진 없는 어두운 톤 | 없음 | charcoal |

**변형 축 (템플릿 설정 값)**
- 커버: `photo`(사진 카드), `fullbleed`(전면 사진), `typo`(글자만)
- 갤러리: `grid`, `stack`, `strip`
- 장식 세트: `frame`, `line`, `paper`, `corner`, `rule`
- 정렬: 중앙 또는 왼쪽
- `photoless`: 사진이 없는 템플릿 여부

**샘플 화면에 쓰는 그림**
- 샘플 사진 자리는 직접 만든 단순 도형 장면(언덕, 바다, 숲, 달, 들판)으로 채운다. 테마 색에서 생성하며 게임 이미지는 쓰지 않는다.

### 4.3 제약

- 장식 요소는 직접 제작한 아이콘과 CSS 질감만 사용한다. 게임 로고, 스크린샷, 아이템 이미지는 쓰지 않는다.
- 색상은 제한적으로 쓰고, 위계를 명확하게 둔다.
- 모바일 청첩장은 데스크톱 화면을 줄인 것이 아니라 별도로 최적화한다.

### 4.4 커플 정보 반영 (차별화 후보, 2차 이후)

서버, 직업, 두 사람의 이야기에 따라 문구와 장식이 자동으로 바뀌는 기능을 검토한다.

### 4.5 편집 범위 (고정 템플릿 + 제한된 테마 옵션)

사용자는 고정된 템플릿을 고르고 내용과 사진을 채운다. 자유 편집기는 두지 않는다.

**사용자가 바꿀 수 있는 항목**
- 텍스트: 제목, 커플 소개, 초대 문구, 날짜와 장소, 찾아오는 방법
- 사진: 대표 사진, 커버 이미지, 갤러리
- 테마 프리셋: 색 조합 (프리셋 4~6개), 글꼴 (2~3개 중 선택), 장식 켜기와 끄기

**사용자가 바꿀 수 없는 항목**
- 블록 순서와 구성 (템플릿마다 고정)
- 블록 추가와 삭제
- 자유 배치, 임의 색상과 CSS 입력

**2차 이후 검토**
- 블록 순서 변경 (템플릿당 2~3개 배치안 중 선택 방식)
- 커플별 색 직접 입력 (사용 가능한 색 팔레트 안에서만)

**구현 방식**
- `invitations` 테이블에는 `template_id`와 함께 `theme_preset`, `font_choice`, `decoration_on` 값만 저장한다.
- 렌더러는 템플릿 설정과 이 세 값을 합쳐 화면을 만든다. 사용자가 임의로 넣는 값은 서버에서 허용 목록으로 검증한다.

### 4.6 테마 프리셋 초안

디자인 시스템의 기존 색(8.2)을 기준으로 하고, 새 색은 최소로 추가한다. 프리셋은 6개, 글꼴 조합은 3개로 시작한다.

**색 프리셋 (`theme_preset`)**

| 값 | 이름 | 배경 | 강조 | 본문 | 보조 | 테두리 | 비고 |
|---|---|---|---|---|---|---|---|
| `champagne` | 샴페인 골드 | #FAF9F6 | #B99B68 | #292B2F | #89857E | #E9E5DD | 기존 기본색 |
| `mono` | 모노 미니멀 | #FFFFFF | #292B2F | #292B2F | #89857E | #E9E5DD | 강조색을 차콜로 |
| `rose` | 더스티 로즈 | #FAF9F6 | #D8B8B5 | #292B2F | #89857E | #E9E5DD | 기존 강조색 |
| `beige` | 웜 베이지 | #E9E5DD | #B99B68 | #292B2F | #89857E | #D8CFC0 | 테두리 색 신규 |
| `charcoal` | 딥 차콜 | #292B2F | #B99B68 | #FAF9F6 | #89857E | #3A3C41 | 다크 톤, 테두리 색 신규 |
| `sage` | 세이지 | #FAF9F6 | #7D8F7A | #292B2F | #89857E | #E9E5DD | 강조색 신규 |

- 신규 색 3개(`#D8CFC0`, `#3A3C41`, `#7D8F7A`)는 템플릿 디자인 확정 때 한 번 더 검토한다.
- 그라데이션, 보라와 파랑 계열, 강한 채도 색은 쓰지 않는다.

**글꼴 조합 (`font_choice`)**

| 값 | 제목 | 본문 | 영문 장식 |
|---|---|---|---|
| `serif_a` | Noto Serif KR | Pretendard | 없음 |
| `serif_b` | 나눔명조 | Pretendard | 없음 |
| `serif_c` | Noto Serif KR | Pretendard | Cormorant Garamond |
| `serif_d` | 고운바탕 | Pretendard | 없음 |

- 본문은 모든 조합 Pretendard로 통일해 가독성을 확보한다.
- 글꼴은 웹 폰트로 불러오므로 라이선스(OFL 등)와 파일 크기를 구현 전에 확인한다.

**장식 (`decoration_on`)**
- 장식 세트는 템플릿마다 정해져 있고, 사용자는 켜기와 끄기만 고른다.
- 장식을 끄면 텍스트와 사진 중심의 레이아웃이 그대로 보이도록 템플릿에서 대체 스타일을 준비한다.

### 4.7 편집기 화면

주소는 `/preview`, 템플릿별 진입은 `/preview/[템플릿 ID]`이다. 로그인 없이 써 볼 수 있는 체험 화면이고, 저장은 프로젝트 기능이 생긴 뒤에 붙인다.

- **내용 탭:** 신랑·신부 이름, 날짜와 시간, 장소, 초대 문구, 소개, 찾아오는 방법 입력
- **사진:** 대표 사진과 갤러리 올려보기. 브라우저에서 즉시 미리 보며, 형식(JPG/PNG/WebP)·크기(10MB)·개수(20장)를 올리기 전에 검사한다. 청첩장을 편집 중이면 서버에 올려 저장하고, 서버도 파일 내용으로 형식을 다시 검증한다. 저장할 때 청첩장에 쓰지 않는 사진은 지운다.
- **디자인 탭:** 템플릿 선택, 색 프리셋 6종, 글꼴 3종, 장식 켜기/끄기
- **기기 전환:** 모바일(390), 태블릿(768), 데스크톱(1200) 폭으로 미리보기
- **공유 탭:** 링크 복사와 QR 코드 생성 (현재 링크는 미리보기 주소이며, 저장 기능 이후 발행 주소로 바뀐다)
- 참석 회신과 방명록은 화면 동작만 있고 저장되지 않는다. 백엔드 연결 후 실제 저장으로 바꾼다.

### 4.8 샘플 갤러리

주소는 `/samples`. 템플릿 10종을 실제 렌더링 썸네일로 보여 주고 분위기 태그(클래식, 미니멀, 사진, 자연, 타이포, 다크 등)로 거를 수 있다. 각 샘플의 미리보기는 `/preview/[템플릿 ID]`로 연결한다. "이 샘플로 제작하기"는 계정과 프로젝트 기능이 생긴 뒤에 추가한다.

### 4.9 메인 페이지

주소는 `/`. 처음 방문한 사람이 "무엇을 할 수 있는지"와 "어떻게 시작하는지"를 한 번에 알 수 있게 한다.

- **구성:** 헤더(샘플, 이용 방법, 기능, 청첩장 만들기) → 히어로 슬라이드 3장 → Invitation 소개 → 샘플 4종 → 이용 방법 3단계(휴대폰 틀 안에 실제 템플릿) → 기능 목록 → 마무리 문구 → 푸터
- **기능 목록 표기:** 지금 쓸 수 있는 기능(디지털 청첩장, 기기별 미리보기, 링크와 QR)과 준비 중인 기능(참석 회신, 좌석, 일정, 갤러리, 방명록)을 구분해 보여 준다. 없는 기능을 있는 것처럼 쓰지 않는다.
- **푸터:** 팬 서비스이며 Square Enix와 무관하다는 고지, FINAL FANTASY XIV 저작권 표기, 운영자, 문의처(이메일, 게임 안 연락처), 약관(준비 중)
- **이미지:** 실제 사람 사진과 게임 이미지는 쓰지 않는다. 직접 만든 도형 장면과 템플릿 렌더링 썸네일로 채운다.
- 슬라이드는 자동 전환하되 마우스를 올리면 멈추고, 움직임 줄이기 설정을 따른다. 모바일은 별도 배치로 최적화한다.

## 5. 사진 정책

### 5.1 업로드 제한

- **파일 크기:** 장당 10MB 이하
- **허용 형식:** JPG, PNG
- **서버 검증:** 확장자만 보지 않고 실제 파일 형식을 확인한다.
- **업로드 수:** 한 번에 최대 20장 (초기값, 조정 가능)

### 5.2 공개 범위와 접근 방식

앨범 단위로 아래 옵션 중 하나를 고를 수 있게 한다.

| 옵션 | 동작 | 용도 |
|---|---|---|
| 전체 공개 | 누구나 열람 가능 | 공개 갤러리 |
| 링크 공유 | 링크를 가진 사람만 열람 | 하객 공유 |
| 서명된 URL (기간 제한) | 발급 후 설정한 시간(기본 24시간)만 열람 가능 | 비공개 사진 |
| 비공개 | 커플과 초대된 멤버만 열람 | 기본값 |

- 서명된 URL은 Cloud Storage의 서명 기능으로 만들고, 만료 시간은 앨범 설정에서 바꿀 수 있게 한다.
- `albums.visibility` 값을 위 네 가지로 확장한다.

### 5.3 보관 기간

- **기준:** 예식 완료 처리 시점부터 180일
- **안내:** 삭제 30일 전과 7일 전에 커플에게 알림을 보낸다.
- **다운로드:** 삭제 전에 앨범 전체를 ZIP으로 받을 수 있게 한다.
- **연장:** 커플이 보관 기간을 한 번 더 연장할 수 있게 한다. (기본 180일 추가)
- **삭제 방식:** Cloud Storage 수명 주기 규칙은 객체가 생성된 날짜 기준이라 예식 완료일 기준과 맞지 않는다. 매일 실행되는 배치 작업으로 만료 대상을 찾아 Cloud Storage 객체와 `photos` 레코드를 함께 삭제한다.
- **백업:** DB 백업에 남아 있는 사진 정보의 보관 기간도 함께 정한다.
- **예식 완료 처리:** 완료 상태 변경 시점을 기준으로 하고, 실수로 완료 처리한 경우 되돌리기 기능을 둔다.
- **하객 업로드 사진:** 커플 사진과 같은 보관 기간을 적용한다.

## 6. 운영과 안전

| 항목 | 방식 | 단계 |
|---|---|---|
| 방명록 신고 | 신고 접수 후 운영자가 숨김 처리 | 1차 |
| 스팸 방지 | 작성 빈도 제한, 비속어 필터 | 1차 |
| 운영자 신고 처리 | 신고 목록과 숨김 처리 최소 화면 | 1차 |
| 커뮤니티 신고와 차단 | 게시글과 댓글 신고, 사용자 차단 | 3차 |
| 커뮤니티 운영 정책 | 게시 규칙과 제재 기준 문서화 | 3차 전 |

## 7. 데이터 모델

### 7.1 1차

| 테이블 | 주요 컬럼 |
|---|---|
| users | id, email, password_hash, nickname, created_at |
| refresh_tokens | id, user_id, token_hash, expires_at, revoked_at, created_at |
| weddings | id, owner_id, title, groom_character, bride_character, world, ceremony_date, ceremony_location, status(planning/completed), completed_at, visibility |
| wedding_members | id, wedding_id, user_id, role(owner/partner/helper), permission(read/write/manage) |
| invitations | id, wedding_id(웨딩당 1개), slug, template_id, theme_preset, font_choice, decoration_on, title, introduction, content(JSON), visibility, published_at |
| guests | id, wedding_id, character_name, world, invitation_status, attendance_status, seat_table_id, notes |
| invitation_responses | id, invitation_id, guest_name, character_name, attendance_status, companion_count, message |
| seating_tables | id, wedding_id, table_name, capacity |
| schedules | id, wedding_id, title, category, start_at, assignee_id, status |
| checklist_items | id, wedding_id, title, assignee_id, due_date, completed, sort_order |
| albums | id, wedding_id, title, visibility (전체 공개, 링크 공유, 서명된 URL, 비공개), signed_url_ttl, retention_until |
| photos | id, album_id, uploader_id, storage_key, file_url, mime_type, size_bytes, description, sort_order |
| guestbook_entries | id, wedding_id, author_name, content, visibility, moderation_status |
| reports | id, reporter_id, target_type, target_id, reason, status |

### 7.2 2차 추가

| 테이블 | 주요 컬럼 |
|---|---|
| events | id, wedding_id, title, description, start_at, end_at, status |
| event_questions | id, event_id, question, question_type, options, correct_answer, sort_order |
| event_responses | id, question_id, participant_name, answer, score, created_at |

### 7.3 3차 추가

| 테이블 | 주요 컬럼 |
|---|---|
| templates | id, creator_id, title, layout (JSON), theme (JSON), visibility (사용자 템플릿 공유용) |
| articles | id, author_id, category, title, content, status, created_at |
| posts | id, author_id, board_id, title, content, status, created_at |
| comments | id, post_id, author_id, content, created_at |
| post_likes | id, post_id, user_id |
| bookmarks | id, post_id, user_id |

- 1차 기본 테이블(users, weddings, wedding_members, invitations, invitation_responses)은 Flyway `V1__init_core.sql`, 갱신 토큰(refresh_tokens)은 `V2__refresh_tokens.sql`에 반영했다.
- 템플릿은 코드의 설정 데이터라 1차에는 `templates` 테이블을 두지 않는다. 사용자 템플릿 공유(3차)에서 추가한다.
- `invitations.content`에는 텍스트 입력값(이름, 날짜, 장소, 초대 문구 등)을 JSON으로 저장한다.
- 소프트 삭제 정책은 상세 설계 단계에서 확정한다.

## 8. API

### 8.1 1차

- **인증:** `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `POST /api/auth/refresh`, `GET /api/users/me`
- **프로젝트와 멤버:** `GET/POST /api/weddings`(사용자당 5개), `GET/PATCH/DELETE /api/weddings/{id}`, `POST /api/weddings/{id}/complete`, `POST /api/weddings/{id}/reopen`, `GET /api/weddings/{id}/members`, `POST /api/weddings/{id}/invitations`, `PATCH /api/weddings/{id}/members/{memberId}`
- **템플릿과 청첩장:** `GET /api/templates`, `GET /api/templates/{id}`, `PUT/GET /api/weddings/{id}/invitation`(저장은 upsert), `POST /api/weddings/{id}/invitation/publish`, `POST /api/weddings/{id}/invitation/unpublish`, `GET /api/invitations/{slug}`(공개, 로그인 불필요), `POST /api/weddings/{id}/images`(사진 업로드), `DELETE /api/weddings/{id}/images/{key}`, `GET /api/images/{key}`(공개, 무작위 키), `POST /api/invitations/{slug}/responses`
- **하객과 좌석:** `GET/POST /api/weddings/{id}/guests`, `PATCH/DELETE /api/guests/{id}`, `GET /api/weddings/{id}/seating`, `PATCH /api/guests/{id}/seat`
- **일정, 사진, 방명록:** `GET/POST /api/weddings/{id}/schedules`, `PATCH /api/schedules/{id}`, `GET/POST /api/weddings/{id}/checklists`, `PATCH /api/checklists/{id}`, `GET/POST /api/weddings/{id}/albums`, `PATCH /api/albums/{id}`, `POST /api/albums/{id}/photos`, `GET /api/albums/{id}/download`, `DELETE /api/photos/{id}`, `GET/POST /api/weddings/{id}/guestbook`, `DELETE /api/guestbook/{id}`
- **신고 (최소):** `POST /api/reports`, `GET /api/admin/reports`, `PATCH /api/admin/reports/{id}`

### 8.2 2차 추가

- `GET/POST /api/weddings/{id}/events`, `PATCH /api/events/{id}`
- `POST /api/events/{id}/questions`, `POST /api/events/{id}/responses`, `GET /api/events/{id}/results`

### 8.3 3차 추가

- `GET/POST /api/articles`, `GET /api/articles/{id}`
- `GET/POST /api/posts`, `GET/PATCH/DELETE /api/posts/{id}`, `POST /api/posts/{id}/comments`, `POST /api/posts/{id}/like`, `POST /api/posts/{id}/bookmark`

### 8.4 인증 방식

- **방식:** JWT를 HttpOnly 쿠키에 담는다. 자바스크립트가 토큰을 읽을 수 없다.
- **쿠키:** `access_token`(15분, 경로 `/`), `refresh_token`(14일, 경로 `/api/auth`). HttpOnly, SameSite=Lax, 운영은 Secure.
- **갱신 토큰:** 난수 값을 만들고 DB에는 SHA-256 해시만 저장한다. 한 번 쓰면 폐기하고 새 토큰을 발급한다(회전). 이미 쓴 토큰이 다시 오면 탈취로 보고 해당 사용자의 모든 갱신 토큰을 폐기한다. 로그아웃은 갱신 토큰을 폐기하고 쿠키를 지운다.
- **비밀번호:** BCrypt 해시. 8자 이상 72바이트 이하.
- **이메일:** 소문자로 정규화해 저장하고 대소문자 구분 없이 중복을 막는다.
- **호출 방식:** 프론트엔드는 `/api/*`를 같은 출처로 프록시해 호출한다(Next.js rewrites). 도메인이 다르면 쿠키가 막히기 때문이다.
- **프론트엔드 연동:** `next.config.ts`의 rewrites가 `/api/*`를 백엔드(`BACKEND_URL`, 기본 `http://localhost:8080`)로 전달한다. `/login`, `/signup` 화면이 있고, 헤더에 로그인 상태(닉네임, 로그아웃)를 보여 준다. 액세스 토큰이 만료되면 `refresh`를 한 번 호출해 로그인을 유지한다. 비밀번호 입력값은 화면 이동 뒤에도 남지 않게 비운다.
- **구현 범위(1단계):** 가입, 로그인, 갱신, 로그아웃, 내 정보 조회. 이메일 인증과 비밀번호 재설정은 보류.

API의 요청과 응답 DTO, 검증 규칙, 오류 코드는 상세 설계에서 확정한다.

## 9. 기술 스택

- **Frontend:** Next.js 16(App Router), React 19, TypeScript, Tailwind CSS 4. Cloud Run에 배포한다. 청첩장 공개 페이지는 SSR로 검색과 첫 화면 로딩을 챙긴다.
- **Backend:** Java, Spring Boot, Spring Security, Spring Data JPA. Cloud Run에 배포한다.
- **Database:** PostgreSQL on Cloud SQL. 백엔드와 같은 Google Cloud 프로젝트에서 관리한다.
- **Storage:** Cloud Storage. 사진 원본을 저장하고, 공개 갤러리는 공유 링크로 연결한다. 비공개 사진은 서명된 URL로 제공한다.
- **Hosting:** Google Cloud Run (프론트엔드와 백엔드 모두).
- **예산:** 출시 초기 월 5만~7만 원 안팎 (Cloud SQL 중심). 사용자가 늘면 구성을 올린다.
- **보류:** Redis, QueryDSL. 필요가 생기면 추가한다.

## 10. 2차 이후 (보류)

- 예식 당일 진행 화면 (현재 진행 단계 표시)
- 예식 아카이브 (사진과 방명록 묶음 보관)
- 드래그 앤 드롭 좌석 배치
- 커플 정보 기반 템플릿 자동 조정
- 사용자 템플릿 공유와 복사
- 관리자 페이지, 신고 처리 화면

## 11. 확인 필요 사항

- FFXIV 팬메이드 고지 문구와 Square Enix 팬 콘텐츠 가이드라인 확인
- 로그인 시도 횟수 제한과 CSRF 대응 방식 확정 (현재는 SameSite=Lax와 같은 출처 호출을 전제)
- 이메일 인증과 비밀번호 재설정 도입 시점
- 방명록과 참석 회신의 스팸 방지 방식 (rate limit과 신고)
- 샘플 10종의 실제 폰트 로딩과 모바일 실기기 확인
- 무료·비상업 운영 여부와 사이트 내 고지 문구
- 약관과 개인정보 처리방침 작성 (회원 기능 전)
- 커뮤니티 운영 정책 초안 (3차 전 작성)
- 예식 완료 처리 UI와 되돌리기 정책 상세화
