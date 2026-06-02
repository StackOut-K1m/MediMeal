# AI Context And File Structure

Codex/Claude가 전체 코드를 매번 읽지 않고 현재 프로젝트를 빠르게 이해하기 위한 문서다.

## 먼저 읽을 파일
- `AGENTS.md`: AI 작업 규칙.
- `AI_CONTEXT.md`: 현재 파일 구조와 핵심 기능 요약.
- `DB_SCHEMA.md`: DB 테이블과 연결 정보.
- `PROJECT_PLAN.md`: 최종적으로 만들 프로젝트 내용.
- `WORKLOG.md`: 현재까지 진행상황.

## 프로젝트 현재 상태
- 프로젝트명: MediMeal
- Backend: Spring Boot
- Frontend: Vue
- DB: MySQL
- 현재 핵심 기능: 사이트/카카오/네이버/구글 회원가입 및 로그인

## Backend 구조
```text
backend/src/main/java/com/medimeal/backend
├─ BackendApplication.java
├─ domain
│  ├─ auth
│  │  ├─ controller/AuthRestController.java
│  │  ├─ dto/LoginRequest.java
│  │  ├─ dto/SignupRequest.java
│  │  └─ service/AuthService.java
│  ├─ social
│  │  ├─ controller/KakaoLoginController.java
│  │  ├─ controller/NaverLoginController.java
│  │  ├─ controller/GoogleLoginController.java
│  │  ├─ dao/SocialAccountDao.java
│  │  ├─ dto/SocialUserProfile.java
│  │  ├─ service/SocialAccountService.java
│  │  └─ service/NaverPendingSignupService.java
│  └─ user
│     └─ dao/UserDao.java
└─ global
   └─ health
      ├─ controller/HealthRestController.java
      └─ service/HealthService.java
```

## Frontend 구조
```text
frontend/src
├─ App.vue
├─ main.js
├─ style.css
├─ api/authApi.js
├─ components/common/AppHeader.vue
├─ components/common/AppFooter.vue
├─ composables/useAuth.js
├─ router/index.js
└─ views
   ├─ HomeView.vue
   └─ LoginView.vue
```

## 기능별 위치
- 사이트 회원가입/로그인: `domain/auth`
- 사용자 DB 접근: `domain/user`
- 카카오/네이버/구글 로그인: `domain/social`
- 로그인 상태 관리: `frontend/src/composables/useAuth.js`
- 로그인/회원가입 화면: `frontend/src/views/LoginView.vue`

## AI 작업 시 주의
- 로그인/회원가입 흐름은 현재 정상 동작 기준으로 본다.
- API 경로와 화면 이동 흐름은 요청 없이 바꾸지 않는다.
- 작업 시작 전 이 문서를 먼저 읽고, 관련 파일만 추가로 확인한다.
- 전체 코드 탐색은 필요할 때만 한다.

## AI에게 요청할 때 쓰기 좋은 문장
```text
AGENTS.md, AI_CONTEXT.md, DB_SCHEMA.md, PROJECT_PLAN.md, WORKLOG.md만 먼저 읽고 필요한 파일만 확인해서 작업해줘.
```
