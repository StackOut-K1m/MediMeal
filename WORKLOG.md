# Worklog And Current Progress

현재 진행상황과 날짜별 작업 기록을 정리한다.

## 2026-06-02

### 기능
- 사이트 계정 회원가입/로그인 구현.
- 카카오 회원가입/로그인 구현.
- 네이버 회원가입/로그인 구현.
- 구글 회원가입/로그인 구현.
- 로그인 후 메인 화면에서 사용자 이름, 이메일, 로그인 방식을 표시.
- 로그아웃 구현.
- `/api/health` 서버/DB 상태 확인 기능 구성.

### 백엔드 구조
- `domain/auth`: 사이트 로그인/회원가입.
- `domain/user`: `users` 테이블 접근.
- `domain/social`: 카카오/네이버/구글 OAuth와 `social_accounts` 처리.
- `global/health`: 상태 확인 API.

### 프론트 구조
- `views`: `HomeView`, `LoginView`.
- `components/common`: `AppHeader`, `AppFooter`.
- `router`: Vue Router 경로 관리.
- `composables`: 로그인 상태 관리.
- `api`: 백엔드 API 호출.

### DB
- 현재 사용하는 테이블: `users`, `social_accounts`.
- 현재 코드에서 사용하지 않는 테이블: `accounts`, `profiles`.

### 검증
- 백엔드 `.\mvnw.cmd clean test` 통과.
- 프론트 `npm.cmd run build` 통과.

## 다음 작업 후보
- 프로필 기능 구현.
- 식단 기록 기능 설계.
- 음식/영양소 DB 설계.
- 비밀번호 찾기 실제 연동 방식 결정.

## 새 진행상황 작성 틀

### 기능
- 

### 구조
- 

### DB
- 

### 검증
- 

### 이슈/메모
- 시작 전 할 일
- AGENTS.md, AI_CONTEXT.md, DB_SCHEMA.md, PROJECT_PLAN.md, WORKLOG.md만 먼저 읽고 현재 프로젝트 상태 파악해줘.
- 그 다음 내가 요청한 작업에 필요한 파일만 확인해서 진행해줘.

- 종료 후 할 일
- 오늘 진행상황 정리해줘.
- AI_CONTEXT.md, DB_SCHEMA.md, PROJECT_PLAN.md, WORKLOG.md 중 필요한 파일만 현재 상태에 맞게 업데이트해줘.