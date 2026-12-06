# EORZEA WEDDING backend

Java 21, Spring Boot 3.5, Gradle.

## 실행 (IntelliJ)
1. `backend` 폴더를 Gradle 프로젝트로 열기
2. `EorzeaWeddingApplication` 실행 (기본 프로필 `local`, 포트 8080)
3. 확인: `GET http://localhost:8080/actuator/health`, `GET http://localhost:8080/api/invitation/options`

## 테스트
`./gradlew test` 또는 IntelliJ에서 `InvitationOptionsControllerTest` 실행

## 규칙
- 허용 목록(`InvitationOptions`)은 프론트엔드 `templates.ts`, `presets.ts`와 같은 값을 유지한다.
- 비밀 값은 저장소에 넣지 않는다. `.env`, 키 파일은 `.gitignore`로 제외된다.
