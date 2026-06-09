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
domain/user/dao/           UserDao.java                   — @Mapper, users 테이블 (insert는 UserInsert로 생성 id 회수, refresh_token 저장·조회, role 조회)
                           UserProfilesDao.java            — @Mapper, user_profiles upsert·initContactEmail
domain/user/dto/           UserProfileResponse, UpdateProfileRequest, UserInsert
domain/community/controller/ CommunityController.java     — 게시글 목록/상세/작성/수정/삭제 + 댓글 (작성자=JWT userId, 삭제는 본인 또는 ADMIN, 수정은 본인만)
domain/community/service/  PostService.java               — 카테고리·길이 검증, 조회수 +1, 본인/관리자 권한 체크, 페이징
domain/community/dao/      PostDao.java · CommentDao.java  — @Mapper (insert는 PostInsert/CommentInsert로 생성 id 회수)
domain/community/dto/      PostCreateRequest, PostUpdateRequest, PostSummary, PostDetail, PostListResponse, CommentCreateRequest, CommentResponse, PostInsert·CommentInsert
resources/mapper/          UserMapper.xml · UserProfilesMapper.xml · SocialAccountMapper.xml · PostMapper.xml · CommentMapper.xml
global/config/             SecurityConfig.java            — SecurityFilterChain(STATELESS), JWT 필터 등록, /api/user/** 및 /api/posts/** 쓰기(POST·PUT·DELETE) 인증 강제, PasswordEncoder(BCrypt)
global/jwt/                JwtUtil.java                   — JWT(access/refresh) 생성·검증 (jjwt 0.13.0, access에 role claim 포함)
                           JwtVerificationFilter.java      — Bearer 토큰 검증 → SecurityContext(principal = userId, role → ROLE_USER/ROLE_ADMIN)
```

## 프론트엔드 구조

`frontend/src/`

```
router/index.js               — / · /login · /forgot-password · /reset-password · /profile · /profile/edit · /community · /community/write · /community/:id · /community/:id/edit (쓰기·수정은 비로그인 가드)
composables/useAuth.js        — 싱글턴: currentUser(userId·role 포함), setCurrentUser, logout, updateName
composables/useProfile.js     — 싱글턴: profile, fetchProfile(userId), saveProfile(userId, data)
composables/useCommunity.js   — 싱글턴: 게시글 목록/상세/댓글 상태, CATEGORIES, 목록·작성·수정·삭제·댓글 함수
api/authApi.js                — /api/auth/* (fetch), requestPasswordReset, resetPassword 포함
api/userApi.js                — /api/user/me (axios), 공유 axios 인스턴스 export
api/communityApi.js           — /api/posts/* (userApi의 axios 인스턴스 재사용 → 인증 자동)
views/HomeView.vue            — OAuth 쿼리 파싱 → localStorage
views/LoginView.vue           — 로그인·회원가입 + 비밀번호 찾기 링크
views/ForgotPasswordView.vue  — 비밀번호 재설정 요청 (이름+이메일)
views/ResetPasswordView.vue   — 새 비밀번호 입력 (?token=)
views/ProfileView.vue         — 내 정보 조회
views/ProfileEditView.vue     — 내 정보 수정
views/CommunityView.vue       — 커뮤니티 글 목록 (카테고리 탭 + 페이징 + 글쓰기)
views/PostDetailView.vue      — 게시글 상세 + 조회수 + 댓글 (작성자/관리자 삭제 버튼)
views/PostEditView.vue        — 게시글 작성·수정 겸용
utils/formatDate.js           — LocalDateTime ISO → 'YYYY-MM-DD HH:mm'
components/profile/
  ProfileCard.vue             — props: user / slot: actions / provider별 색상
  ProfileEditForm.vue         — props: initial, errorMsg / emit: save, cancel
components/common/            — AppHeader.vue, AppFooter.vue
```

## DB 테이블

```
users             id, email(null가능), password(null가능), name, profile_image_url,
                  refresh_token(null가능, JWT refresh 저장), role(USER/ADMIN, 기본 USER), created_at
user_profiles     id(PK+FK), nickname, phone, birth_date, gender, height, weight,
                  activity_level, health_goal, allergy, contact_email, updated_at
social_accounts   id, user_id(FK), provider, provider_user_id, email, created_at
posts             id, user_id(FK), category(DIET/QUESTION/REVIEW/INFO/CHAT/FEEDBACK), title, content, view_count, created_at, updated_at
post_comments     id, post_id(FK), user_id(FK), content, created_at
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
| GET | `/api/posts` | 게시글 목록 (카테고리 필터 + 페이징) |
| GET | `/api/posts/{postId}` | 게시글 상세 (조회수 +1) |
| POST | `/api/posts` | 게시글 작성 (**인증 필요**) |
| PUT | `/api/posts/{postId}` | 게시글 수정 (**작성자 본인**) |
| DELETE | `/api/posts/{postId}` | 게시글 삭제 (**본인 또는 ADMIN**) |
| GET | `/api/posts/{postId}/comments` | 댓글 목록 |
| POST | `/api/posts/{postId}/comments` | 댓글 작성 (**인증 필요**) |
| DELETE | `/api/posts/{postId}/comments/{commentId}` | 댓글 삭제 (**본인 또는 ADMIN**) |

## Spring Security (JWT 기반, 무상태 STATELESS)

- 비밀번호는 `BCryptPasswordEncoder`로 암호화 저장. 기존 평문은 로그인 성공 시 BCrypt로 자동 마이그레이션
- 로그인(사이트·소셜) 성공 시 `JwtUtil`로 access(기본 30분, userId/email/name/role) + refresh(기본 14일, userId) 발급 (소셜은 role 미지정 → USER)
- refresh 토큰을 `users.refresh_token`에 저장 → 재발급 시 DB 대조, 로그아웃·강제만료 시 NULL (JWT 로그아웃 불가 약점 보완)
- `JwtVerificationFilter`(OncePerRequestFilter)가 Bearer 토큰 검증 → `SecurityContext`(principal = userId, role → `ROLE_USER`/`ROLE_ADMIN` 권한)
- 접근 제어: `/api/user/**` 와 `/api/posts/**` 쓰기(POST·PUT·DELETE)는 `authenticated()` (미인증 시 401), 게시글 조회(GET) 포함 그 외는 `permitAll`. 세션 미생성(`STATELESS`)
- 관리자(ADMIN): 게시글·댓글 삭제 시 `CommunityController`가 ROLE_ADMIN 여부를 판단해 `PostService`에 전달 → 본인이 아니어도 삭제 허용. 관리자 지정은 DB에서 `role='ADMIN'`으로 직접 설정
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
