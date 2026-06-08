# AGENTS.md

OpenAI Codex가 이 레포지토리에서 작업할 때 참고하는 가이드입니다.

## 프로젝트 개요

MediMeal — 식단·복약·건강 기록 개인 루틴 관리 플랫폼.

- **기술 스택**: Vue 3 (Composition API, JavaScript), Axios, Spring Boot + MyBatis(XML 매퍼) (Java 21), Spring Security (**JWT 기반, 무상태 STATELESS**), MySQL
- **TypeScript 미사용** / **JPA·ORM 미사용** — DAO는 `@Mapper` 인터페이스 + `resources/mapper/*.xml`
- DTO는 일반 Java 클래스/record를 사용하고, 서비스·컨트롤러는 생성자 직접 주입을 사용한다. `map-underscore-to-camel-case=true`
- **DB**: `medimeal` (localhost:3306, 계정: `ssafy`/`ssafy`)

## 백엔드 구조

`backend/src/main/java/com/medimeal/backend/`

```
domain/auth/controller/    AuthRestController.java        — 회원가입·로그인(토큰 발급)·토큰 재발급(/refresh)·로그아웃(/logout)·비밀번호 재설정
domain/auth/service/       AuthService.java               — 로그인 검증(BCrypt)·JWT 발급·refresh 재발급·로그아웃(refresh 무효화)
                           CustomUserDetailsService.java   — Spring Security UserDetailsService (현재 JWT 흐름에서는 미사용)
                           PasswordResetTokenService.java  — 재설정 토큰 in-memory 관리 (30분 만료)
                           PasswordResetEmailService.java  — 재설정 링크 이메일 발송
domain/auth/dto/           LoginRequest, SignupRequest
                           ForgotPasswordRequest, ResetPasswordRequest, PasswordResetToken
domain/social/controller/  KakaoLoginController           — 로그인 성공 시 JWT 발급, 리다이렉트에 userId + 토큰 포함
                           NaverLoginController            — auth_type=reauthenticate, signup callback에서 가입 처리, JWT 발급
                           GoogleLoginController            — JWT 발급
domain/social/service/     SocialAccountService.java
domain/social/dao/         SocialAccountDao.java
domain/user/controller/    UserController.java             — GET/PUT /api/user/me (JWT 토큰의 userId로 본인 식별, @AuthenticationPrincipal)
domain/user/service/       UserService.java
domain/user/dao/           UserDao.java                   — @Mapper, users 테이블 (insert는 UserInsert로 생성 id 회수, refresh_token 저장·조회)
                           UserProfilesDao.java            — @Mapper, user_profiles upsert·initContactEmail
domain/user/dto/           UserProfileResponse, UpdateProfileRequest, UserInsert
resources/mapper/          UserMapper.xml · UserProfilesMapper.xml · SocialAccountMapper.xml
global/config/             SecurityConfig.java            — SecurityFilterChain(STATELESS), JWT 필터 등록, /api/user/** 인증 강제, PasswordEncoder(BCrypt)
global/jwt/                JwtUtil.java                   — JWT(access/refresh) 생성·검증 (jjwt 0.13.0)
                           JwtVerificationFilter.java      — Bearer 토큰 검증 → SecurityContext(principal = userId)
```

## 프론트엔드 구조

`frontend/src/`

```
router/index.js               — / · /login · /forgot-password · /reset-password · /profile · /profile/edit (비로그인 가드)
composables/useAuth.js        — 싱글턴: currentUser(userId 포함), setCurrentUser, logout, updateName
composables/useProfile.js     — 싱글턴: profile, fetchProfile(userId), saveProfile(userId, data)
api/authApi.js                — /api/auth/* (fetch), requestPasswordReset, resetPassword 포함
api/userApi.js                — /api/user/me (axios)
views/HomeView.vue            — OAuth 쿼리 파싱 → localStorage
views/LoginView.vue           — 로그인·회원가입 + 비밀번호 찾기 링크
views/ForgotPasswordView.vue  — 비밀번호 재설정 요청 (이름+이메일)
views/ResetPasswordView.vue   — 새 비밀번호 입력 (?token=)
views/ProfileView.vue         — 내 정보 조회
views/ProfileEditView.vue     — 내 정보 수정
components/profile/
  ProfileCard.vue             — props: user / slot: actions / provider별 색상
  ProfileEditForm.vue         — props: initial, errorMsg / emit: save, cancel
components/common/            — AppHeader.vue, AppFooter.vue
```

## DB 테이블

```
users             id, email(null가능), password(null가능), name, profile_image_url,
                  refresh_token(null가능, JWT refresh 저장), created_at
user_profiles     id(PK+FK), nickname, phone, birth_date, gender, height, weight,
                  activity_level, health_goal, allergy, contact_email, updated_at
social_accounts   id, user_id(FK), provider, provider_user_id, email, created_at
```

- 프로필 API 식별자: 클라이언트가 보낸 값이 아니라 **검증된 JWT 토큰의 userId**(principal)로 식별 (위변조 차단, 소셜 email null 대응)
- `contact_email`: 비밀번호 찾기·알림용. 사이트/네이버/구글 회원가입 시 자동 설정, 카카오는 직접 입력 (이메일 없을 수 있음)
- `user_profiles`는 첫 저장 시 INSERT, 이후 ON DUPLICATE KEY UPDATE

## 주요 API

| Method | URL | 설명 |
|---|---|---|
| POST | `/api/auth/signup` | 회원가입 |
| POST | `/api/auth/login` | 로그인 (userId + accessToken/refreshToken 응답) |
| POST | `/api/auth/refresh` | access 토큰 재발급 (body: refreshToken) |
| POST | `/api/auth/logout` | 로그아웃 (body: refreshToken → DB refresh 무효화) |
| GET | `/api/auth/verify?token=` | 사이트 회원가입 이메일 인증 |
| POST | `/api/auth/forgot-password` | 비밀번호 재설정 요청 (body: name, email) |
| POST | `/api/auth/reset-password` | 비밀번호 재설정 (body: token, newPassword) |
| POST | `/api/auth/naver/signup/confirm?token=` | 네이버 회원가입 확인 API |
| GET | `/api/user/me` | 프로필 조회 (**인증 필요**, 토큰 userId로 식별) |
| PUT | `/api/user/me` | 프로필 수정 (**인증 필요**, 토큰 userId로 식별) |

## Spring Security (JWT 기반, 무상태 STATELESS)

- 비밀번호는 `BCryptPasswordEncoder`로 암호화 저장. 기존 평문은 로그인 성공 시 BCrypt로 자동 마이그레이션
- 로그인(사이트·소셜) 성공 시 `JwtUtil`로 access(기본 30분, userId/email/name) + refresh(기본 14일, userId) 발급
- refresh 토큰을 `users.refresh_token`에 저장 → 재발급 시 DB 대조, 로그아웃·강제만료 시 NULL (JWT 로그아웃 불가 약점 보완)
- `JwtVerificationFilter`(OncePerRequestFilter)가 Bearer 토큰 검증 → `SecurityContext`(principal = userId)
- 접근 제어: `/api/user/**` 는 `authenticated()` (미인증 시 401), 그 외는 `permitAll`. 세션 미생성(`STATELESS`)
- 시크릿/만료: `application.properties`의 `medimeal.jwt.secret`/`access-exp-min`/`refresh-exp-min` (secret은 `MEDIMEAL_JWT_SECRET` 환경변수로 오버라이드 가능)
- CSRF 비활성화 (REST + SPA + 토큰). 커스텀 OAuth(`/oauth2/**`)는 `oauth2-client` 미사용으로 충돌 없음

## 실행 및 검증

```powershell
# 백엔드
cd backend
.\mvnw spring-boot:run
.\mvnw clean test

# 프론트엔드
cd frontend
npm install
npm run dev
npm run build
```

## 코드 수정 원칙

- 요청받은 문제만 수정한다.
- 관련 없는 리팩토링, 파일 구조 변경, 네이밍 변경, 포맷팅 변경 금지.
- 동작에 필요한 최소 변경만 수행한다.
- 요청하지 않은 기능 추가, UI 변경, 성능 개선 금지.
- 기존 코드 스타일과 패턴을 따른다.
- 대규모 변경 시 먼저 계획과 영향 범위를 보고한다.

## 금지

- 전체 파일 재작성 금지.
- import 정리, 포맷팅, 변수명 변경만을 위한 수정 금지.
- 요청과 무관한 테스트 코드, 설정 파일, 의존성 변경 금지.
- 문제 해결과 무관한 리팩토링 금지.
