# CLAUDE.md

이 파일은 Claude Code(claude.ai/code)가 이 레포지토리에서 작업할 때 참고하는 가이드입니다.

## 프로젝트 개요

MediMeal은 개인 건강 루틴 관리 플랫폼(식단·약·건강 기록)입니다.
- **구현 완료**: 회원 인증(사이트 + 카카오/네이버/구글 OAuth), 내 정보 조회/수정, 비밀번호 재설정(이메일 링크 방식)
- **예정**: 식단 기록, 약 복용 관리, 챗봇

## 실행 명령어

### 백엔드 (Spring Boot + Maven)

```powershell
cd backend
.\mvnw spring-boot:run        # 개발 서버 실행 (:8080)
.\mvnw clean test             # 전체 테스트 실행
.\mvnw clean package          # JAR 빌드
```

### 프론트엔드 (Vue 3 + Vite)

```powershell
cd frontend
npm install                   # 의존성 설치
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned  # npm이 안 될 경우
npm run dev                   # 개발 서버 실행 (:5173, /api → :8080 프록시)
npm run build                 # 프로덕션 빌드
```

### 실행 순서

백엔드(`:8080`)를 먼저 실행한 후 프론트엔드(`:5173`)를 실행합니다.

## 아키텍처

### 기술 스택

- **프론트엔드**: Vue 3 (Composition API), Vue Router, Axios, Vite — **TypeScript 미사용, 순수 JavaScript**
- **백엔드**: Spring Boot, Java 21, **MyBatis (XML 매퍼)**, Spring Security (세션 기반) — JPA/ORM 미사용
- **데이터베이스**: MySQL (`medimeal` DB, 접속 정보: `ssafy`/`ssafy`)

### 데이터 흐름

```
브라우저 (Vue SPA)
  → /api/* (Vite 프록시) → Spring Boot @RestController
  → 서비스 레이어 → DAO (@Mapper 인터페이스) → MyBatis XML 매퍼 → MySQL
```

- DAO는 `@Mapper` 인터페이스, SQL은 `resources/mapper/*.xml`에 분리
- DTO는 일반 Java 클래스/record를 사용하고, 서비스·컨트롤러는 생성자 직접 주입을 사용
- `map-underscore-to-camel-case=true` (snake_case 컬럼 → camelCase 필드 자동 매핑)
- INSERT 자동 생성 키는 `useGeneratedKeys`로 회수 (`UserInsert` 파라미터 객체)

### 백엔드 도메인 구조

`backend/src/main/java/com/medimeal/backend/`

```
domain/
  auth/
    controller/   AuthRestController.java        — 회원가입·로그인·비밀번호 재설정 (응답에 userId 포함)
    dto/          LoginRequest, SignupRequest
                  ForgotPasswordRequest, ResetPasswordRequest, PasswordResetToken
    service/      AuthService.java               — 비밀번호 BCrypt 암호화·로그인 검증
                  CustomUserDetailsService.java   — Spring Security UserDetailsService (email 기반)
                  PasswordResetTokenService.java  — 재설정 토큰 in-memory 관리 (30분 만료)
                  PasswordResetEmailService.java  — 재설정 링크 이메일 발송
  social/
    controller/   KakaoLoginController            — 리다이렉트 URL에 userId 포함
                  NaverLoginController            — auth_type=reauthenticate, signup callback에서 가입 처리
                  GoogleLoginController
    dao/          SocialAccountDao.java
    dto/          SocialUserProfile.java
    service/      SocialAccountService.java, NaverPendingSignupService.java
  user/
    controller/   UserController.java             — GET/PUT /api/user/me (userId 기반)
    service/      UserService.java
    dao/          UserDao.java                    — @Mapper, users 테이블 (insert는 UserInsert로 생성 id 회수)
                  UserProfilesDao.java            — @Mapper, user_profiles upsert·initContactEmail
    dto/          UserProfileResponse, UpdateProfileRequest, UserInsert(생성키용)
global/
  config/         SecurityConfig.java            — SecurityFilterChain, PasswordEncoder(BCrypt)

resources/mapper/  UserMapper.xml · UserProfilesMapper.xml · SocialAccountMapper.xml
```

### 프론트엔드 구조

`frontend/src/`

```
router/index.js               — 라우트: / · /login · /forgot-password · /reset-password · /profile · /profile/edit (비로그인 가드)
composables/
  useAuth.js                  — 모듈 싱글턴: currentUser(userId 포함), setCurrentUser, logout, updateName
  useProfile.js               — 모듈 싱글턴: profile, fetchProfile(userId), saveProfile(userId, data)
api/
  authApi.js                  — /api/auth/* (fetch 기반), requestPasswordReset, resetPassword 포함
  userApi.js                  — /api/user/me (axios 기반)
views/
  HomeView.vue                — OAuth 리다이렉트 쿼리 파싱 → localStorage 저장
  LoginView.vue               — 사이트 로그인/회원가입 + 소셜 버튼 + 비밀번호 찾기 링크
  ForgotPasswordView.vue      — 비밀번호 재설정 요청 (이름+이메일 입력)
  ResetPasswordView.vue       — 새 비밀번호 입력 (?token= 쿼리 파라미터 사용)
  ProfileView.vue             — 내 정보 조회 (섹션별 카드 레이아웃)
  ProfileEditView.vue         — 내 정보 수정 페이지 (/profile/edit)
components/
  common/                     — AppHeader.vue (헤더 이름 클릭 → /profile), AppFooter.vue
  profile/
    ProfileCard.vue           — 아바타·이름·provider 뱃지 (provider별 색상)
    ProfileEditForm.vue       — 전체 프로필 수정 폼 (props + emit)
```

### 인증 흐름

- **사이트 회원가입**: `POST /api/auth/signup` → 인증 메일 발송 → `/api/auth/verify?token=` → 사용자 생성
- **사이트 로그인**: `POST /api/auth/login` → 응답에 `userId` 포함 → `localStorage`에 `{name, email, provider, userId}` 저장
- **소셜 로그인**: 백엔드 OAuth 처리 → `/?login=success&userId=...&provider=...&name=...` 리다이렉트 → `HomeView`가 파싱 후 `localStorage` 저장
- **비밀번호 재설정**: `POST /api/auth/forgot-password` (이름+이메일) → 재설정 링크 메일 발송 → `/reset-password?token=` → `POST /api/auth/reset-password` → `/login?passwordReset=success`
  - 사이트 계정 전용 (소셜 계정은 비밀번호 없음)
  - 토큰 유효시간 30분, in-memory 저장
- **식별자 원칙**: 프로필 API는 email 대신 `userId` 사용 (카카오 등 email null 계정 대응)

### Spring Security (세션 기반, 1단계 골격 적용 완료)

- **비밀번호**: `BCryptPasswordEncoder`로 암호화 저장. 회원가입/비밀번호 재설정 시 암호화
- **자동 마이그레이션**: 기존 평문 비밀번호는 로그인 성공 시 BCrypt로 자동 재저장 (`AuthService.passwordMatches`)
- **세션 생성**: `POST /api/auth/login` 성공 시 `SecurityContext`를 세션에 저장 → `JSESSIONID` 쿠키 발급
- **접근 제어**: 현재는 `anyRequest().permitAll()` (1단계 골격 — 기존 흐름 유지). 엔드포인트별 보호는 다음 단계에서 강화 예정
- **CSRF**: REST + SPA 구조이므로 비활성화
- **소셜 로그인 경로**: 커스텀 OAuth(`/oauth2/**`, `/login/oauth2/**`)는 `spring-security-oauth2-client` 미사용으로 충돌 없음 (Spring Security가 점유하지 않음)

### 데이터베이스 테이블

```
users             — id, email(nullable), password(nullable), name, profile_image_url, created_at
user_profiles     — id(FK→users.id), nickname, phone, birth_date, gender, height, weight,
                    activity_level, health_goal, allergy, contact_email, updated_at
social_accounts   — id, user_id(FK), provider, provider_user_id, email, created_at
```

- `user_profiles`는 첫 수정 저장 시 INSERT, 이후 UPDATE (`ON DUPLICATE KEY UPDATE`)
- `contact_email`: 비밀번호 찾기·알림용. 사이트/네이버/구글 회원가입 시 자동 설정, 카카오는 직접 입력 (이메일 없을 수 있음)
- OAuth 클라이언트 ID/시크릿: `backend/src/main/resources/application.properties`에 저장
- `frontend.reset-password-uri`: 비밀번호 재설정 링크 기본 URL (`http://localhost:5173/reset-password`)

### 주요 API 엔드포인트

| Method | URL | 설명 |
|---|---|---|
| POST | `/api/auth/signup` | 회원가입 |
| POST | `/api/auth/login` | 로그인 (응답: userId 포함) |
| POST | `/api/auth/logout` | 로그아웃 |
| GET | `/api/auth/verify?token=` | 사이트 회원가입 이메일 인증 |
| POST | `/api/auth/forgot-password` | 비밀번호 재설정 요청 (body: name, email) |
| POST | `/api/auth/reset-password` | 비밀번호 재설정 (body: token, newPassword) |
| POST | `/api/auth/naver/signup/confirm?token=` | 네이버 회원가입 확인 API |
| GET | `/api/user/me?userId=` | 프로필 조회 |
| PUT | `/api/user/me` | 프로필 수정 (body: userId) |

## 코드 수정 규칙

- 요청받은 내용만 수정한다 — 관련 없는 리팩토링, 이름 변경, 포맷팅, 파일 구조 변경 금지.
- 수정은 문제 해결에 필요한 최소 범위만.
- 명시적으로 요청하지 않은 기능 추가, UI 변경, 성능 개선 금지.
- 대규모 변경이 필요하다고 판단되면 코드 수정 전에 계획과 영향 범위를 먼저 설명한다.
- 전체 파일 재작성 금지.
