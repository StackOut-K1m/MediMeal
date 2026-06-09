# MediMeal TODO

앞으로 할 일을 기능별로 정리한다.

## 다음 목표 후보
- 프로필 입력/수정 기능 설계 및 구현.
- 식단 기록 기능 설계 및 구현.
- 음식/영양소 데이터 구조 설계.
- 사용자 목표 칼로리/단백질/나트륨 등 목표 설정 기능.
- 비밀번호 찾기 실제 메일 또는 소셜 메시지 연동 방식 검토.

## 백엔드
- `domain/profile` 추가 여부 검토.
- `domain/meal` 추가 여부 검토.
- 비밀번호 암호화 적용 여부 검토.
- 소셜 로그인 provider 확장 방식 유지.

## 프론트
- 로그인/회원가입 화면 이후 실제 서비스 화면 확장.
- 프로필 화면 추가.
- 식단 기록 화면 추가.
- 공통 버튼/폼 컴포넌트 분리 여부 검토.

## DB
- `users`, `social_accounts` 기준 유지.
- `accounts`, `profiles`는 현재 코드에서 사용하지 않으므로 삭제 또는 보관 여부 결정.
- 추후 식단 기능용 테이블 설계 필요.

## 보류
- JWT 도입 여부.
- Spring Security 도입 여부.
- OAuth 계정 연결/해제 기능.
- Spring Boot 4 후반 정리 단계에서 spring-boot-jackson2 의존성 제거 검토.
현재 diet/food 도메인에서 com.fasterxml.jackson.* API를 직접 사용 중이므로,
Jackson 3 또는 Boot 4 권장 JSON 처리 방식으로 리팩터링 필요.
