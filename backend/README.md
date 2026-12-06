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
- 테스트 프로필(`test`)은 DB 없이 실행된다.
