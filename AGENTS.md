# AGENTS.md

OpenAI Codex가 이 레포지토리에서 작업할 때 참고하는 가이드입니다.

## 프로젝트 개요

MediMeal — 식단·복약·건강 기록 개인 루틴 관리 플랫폼.

- **기술 스택**: Vue 3 (Composition API, JavaScript), Axios, Spring Boot + Spring JDBC (Java 21), MySQL
- **TypeScript 미사용** / **MyBatis·JPA·ORM 미사용** — 순수 Spring JDBC
- **DB**: `medimeal` (localhost:3306, 계정: `ssafy`/`ssafy`)

## 백엔드 구조

`backend/src/main/java/com/medimeal/backend/`

```
domain/auth/controller/    AuthRestController.java        — 회원가입·로그인 (userId 응답 포함)
domain/auth/service/       AuthService.java
domain/auth/dto/           LoginRequest, SignupRequest
domain/social/controller/  KakaoLoginController           — 리다이렉트에 userId 포함
                           NaverLoginController            — 회원가입 확인 단계 없음
                           GoogleLoginController
domain/social/service/     SocialAccountService.java
domain/social/dao/         SocialAccountDao.java
domain/user/controller/    UserController.java             — GET/PUT /api/user/me
domain/user/service/       UserService.java
domain/user/dao/           UserDao.java                   — users 테이블
                           UserProfilesDao.java            — user_profiles upsert
domain/user/dto/           UserProfileResponse, UpdateProfileRequest
global/health/controller/  HealthRestController.java      — /api/health
```

## 프론트엔드 구조

`frontend/src/`

```
router/index.js               — / · /login · /profile · /profile/edit (비로그인 가드)
composables/useAuth.js        — 싱글턴: currentUser(userId 포함), setCurrentUser, logout, updateName
composables/useProfile.js     — 싱글턴: profile, fetchProfile(userId), saveProfile(userId, data)
api/authApi.js                — /api/auth/* (fetch)
api/userApi.js                — /api/user/me (axios)
views/HomeView.vue            — OAuth 쿼리 파싱 → localStorage
views/LoginView.vue           — 로그인·회원가입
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
- `contact_email`: 비밀번호 찾기용. 사이트 계정은 users.email 기본값, 소셜은 직접 입력
- `user_profiles`는 첫 저장 시 INSERT, 이후 ON DUPLICATE KEY UPDATE

## 주요 API

| Method | URL | 설명 |
|---|---|---|
| POST | `/api/auth/signup` | 회원가입 |
| POST | `/api/auth/login` | 로그인 (userId 포함 응답) |
| GET | `/api/user/me?userId=` | 프로필 조회 |
| PUT | `/api/user/me` | 프로필 수정 (body에 userId) |
| GET | `/api/health` | 서버·DB 상태 |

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
