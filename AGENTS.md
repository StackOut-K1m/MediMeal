# AGENTS.md

OpenAI Codex가 이 레포지토리에서 작업할 때 참고하는 가이드입니다.

## 프로젝트 개요

MediMeal — 식단·복약·건강 기록 개인 루틴 관리 플랫폼.

- **기술 스택**: Vue 3 (Composition API, JavaScript), Axios, Spring Boot + MyBatis(XML 매퍼) (Java 21), Spring Security (세션 기반), MySQL
- **TypeScript 미사용** / **JPA·ORM 미사용** — DAO는 `@Mapper` 인터페이스 + `resources/mapper/*.xml`
- DTO는 일반 Java 클래스/record를 사용하고, 서비스·컨트롤러는 생성자 직접 주입을 사용한다. `map-underscore-to-camel-case=true`
- **DB**: `medimeal` (localhost:3306, 계정: `ssafy`/`ssafy`)

## 백엔드 구조

`backend/src/main/java/com/medimeal/backend/`

```
domain/auth/controller/    AuthRestController.java        — 회원가입·로그인·비밀번호 재설정 (userId 응답 포함)
domain/auth/service/       AuthService.java               — 비밀번호 BCrypt 암호화·로그인 검증
                           CustomUserDetailsService.java   — Spring Security UserDetailsService (email 기반)
                           PasswordResetTokenService.java  — 재설정 토큰 in-memory 관리 (30분 만료)
                           PasswordResetEmailService.java  — 재설정 링크 이메일 발송
domain/auth/dto/           LoginRequest, SignupRequest
                           ForgotPasswordRequest, ResetPasswordRequest, PasswordResetToken
domain/social/controller/  KakaoLoginController           — 리다이렉트에 userId 포함
                           NaverLoginController            — auth_type=reauthenticate, signup callback에서 가입 처리
                           GoogleLoginController
domain/social/service/     SocialAccountService.java
domain/social/dao/         SocialAccountDao.java
domain/user/controller/    UserController.java             — GET/PUT /api/user/me
domain/user/service/       UserService.java
domain/user/dao/           UserDao.java                   — @Mapper, users 테이블 (insert는 UserInsert로 생성 id 회수)
                           UserProfilesDao.java            — @Mapper, user_profiles upsert·initContactEmail
domain/user/dto/           UserProfileResponse, UpdateProfileRequest, UserInsert
resources/mapper/          UserMapper.xml · UserProfilesMapper.xml · SocialAccountMapper.xml
global/config/             SecurityConfig.java            — SecurityFilterChain, PasswordEncoder(BCrypt)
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
users             id, email(null가능), password(null가능), name, profile_image_url, created_at
user_profiles     id(PK+FK), nickname, phone, birth_date, gender, height, weight,
                  activity_level, health_goal, allergy, contact_email, updated_at
social_accounts   id, user_id(FK), provider, provider_user_id, email, created_at
```

- 프로필 API 식별자: `email` 아닌 `userId` 사용 (소셜 계정 email null 대응)
- `contact_email`: 비밀번호 찾기·알림용. 사이트/네이버/구글 회원가입 시 자동 설정, 카카오는 직접 입력 (이메일 없을 수 있음)
- `user_profiles`는 첫 저장 시 INSERT, 이후 ON DUPLICATE KEY UPDATE

## 주요 API

| Method | URL | 설명 |
|---|---|---|
| POST | `/api/auth/signup` | 회원가입 |
| POST | `/api/auth/login` | 로그인 (userId 포함 응답) |
| POST | `/api/auth/logout` | 로그아웃 (Spring Security 처리) |
| GET | `/api/auth/verify?token=` | 사이트 회원가입 이메일 인증 |
| POST | `/api/auth/forgot-password` | 비밀번호 재설정 요청 (body: name, email) |
| POST | `/api/auth/reset-password` | 비밀번호 재설정 (body: token, newPassword) |
| POST | `/api/auth/naver/signup/confirm?token=` | 네이버 회원가입 확인 API |
| GET | `/api/user/me?userId=` | 프로필 조회 |
| PUT | `/api/user/me` | 프로필 수정 (body에 userId) |

## Spring Security (세션 기반, 1단계 골격)

- 비밀번호는 `BCryptPasswordEncoder`로 암호화 저장. 기존 평문은 로그인 성공 시 BCrypt로 자동 마이그레이션
- `POST /api/auth/login` 성공 시 `SecurityContext`를 세션에 저장 → `JSESSIONID` 쿠키 발급
- 접근 제어는 현재 `anyRequest().permitAll()` (기존 흐름 유지), 엔드포인트 보호는 다음 단계에서 강화
- CSRF 비활성화 (REST + SPA). 커스텀 OAuth(`/oauth2/**`)는 `oauth2-client` 미사용으로 충돌 없음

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
