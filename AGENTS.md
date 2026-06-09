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
domain/user/dao/           UserDao.java                   — @Mapper, users 테이블 (insert는 UserInsert로 생성 id 회수, findRoleByEmail로 role 조회)
                           UserProfilesDao.java            — @Mapper, user_profiles upsert·initContactEmail
domain/user/dto/           UserProfileResponse, UpdateProfileRequest, UserInsert
domain/food/controller/    FoodController.java             — 식품 검색·상세 조회
domain/food/service/       FoodService.java                — DB 검색 + 외부 API 상세 fallback
                           FoodApiClient.java              — 식품영양성분 공공 API 호출
                           FoodImportService.java          — 공공 API → foods upsert
domain/food/dao/           FoodDao.java                    — @Mapper, foods 테이블
domain/medication/controller/
                           MedicationController.java       — 약품 검색·상세·내 약 등록/삭제
domain/medication/service/ MedicationService.java          — DB 검색 + 외부 API 상세 fallback
                           MedicationApiClient.java        — e약은요 공공 API 호출
                           MedicationImportService.java    — 공공 API → medications upsert
domain/medication/dao/     MedicationDao.java              — @Mapper, medications/user_medications
domain/diet/controller/    DietController.java             — 날짜별 식단 조회·음식 추가/삭제·약물 추가/동기화
domain/diet/service/       DietService.java                — 음식 addFood(끼니·수량·entryId)/deleteFood, 약물 추가/동기화
                           DietJsonService.java, DietContextBuilder.java
domain/diet/client/        FoodServiceDietClient.java      — FoodService로 실제 음식 영양 스냅샷 조회
                           MedicationServiceDietClient.java · UserServiceDietClient.java
domain/community/controller/
                           CommunityController.java        — 게시글·댓글 API
domain/community/service/  PostService.java                — 게시글/댓글 검증·권한 확인
domain/community/dao/      PostDao.java · CommentDao.java  — @Mapper, posts/post_comments
domain/admin/controller/   AdminImportController.java      — 식품·약물 데이터 import 수동 실행
resources/mapper/          UserMapper.xml · UserProfilesMapper.xml · SocialAccountMapper.xml
                           FoodMapper.xml · MedicationMapper.xml · DietMapper.xml
                           PostMapper.xml · CommentMapper.xml
global/config/             SecurityConfig.java            — SecurityFilterChain, PasswordEncoder(BCrypt)
global/exception/          GlobalExceptionHandler.java    — IllegalArgumentException → HTTP 400 (@RestControllerAdvice)
```

> 기능별 상세: [docs/DIET_FOOD_LOG.md](docs/DIET_FOOD_LOG.md)(식단 음식 기록), [docs/ADMIN_ROLE.md](docs/ADMIN_ROLE.md)(관리자 권한)

## 프론트엔드 구조

`frontend/src/`

```
router/index.js               — / · /login · /forgot-password · /reset-password · /profile · /profile/edit · /medications · /diet · /community/*
composables/useAuth.js        — 싱글턴: currentUser(userId 포함), setCurrentUser, logout, updateName
composables/useProfile.js     — 싱글턴: profile, fetchProfile(userId), saveProfile(userId, data)
composables/useCommunity.js   — 게시글 목록·상세·댓글 상태와 API 호출
api/authApi.js                — /api/auth/* (fetch), requestPasswordReset, resetPassword 포함
api/userApi.js                — /api/user/me (axios)
api/medicationApi.js          — /api/medications, /api/users/{userId}/medications
api/dietApi.js                — /api/foods/search, /api/diets/{userId}(조회·음식 추가/삭제)
api/communityApi.js           — /api/posts, /api/posts/{postId}/comments
views/HomeView.vue            — OAuth 쿼리 파싱 → localStorage
views/LoginView.vue           — 로그인·회원가입 + 비밀번호 찾기 링크
views/ForgotPasswordView.vue  — 비밀번호 재설정 요청 (이름+이메일)
views/ResetPasswordView.vue   — 새 비밀번호 입력 (?token=)
views/ProfileView.vue         — 내 정보 조회
views/ProfileEditView.vue     — 내 정보 수정
views/MedicationTestView.vue  — 약품 검색·상세·내 약 등록 테스트 화면
views/DietView.vue            — 날짜별 끼니(아침/점심/저녁/간식)·수량 음식 등록/삭제, 하루 영양 합계
views/CommunityView.vue       — 게시글 목록
views/PostDetailView.vue      — 게시글 상세·댓글
views/PostEditView.vue        — 게시글 작성·수정
components/profile/
  ProfileCard.vue             — props: user / slot: actions / provider별 색상
  ProfileEditForm.vue         — props: initial, errorMsg / emit: save, cancel
components/common/            — AppHeader.vue, AppFooter.vue
```

## DB 테이블

```
users             id, email(null가능), password(null가능), name, role(USER|ADMIN), profile_image_url, created_at
user_profiles     id(PK+FK), nickname, phone, birth_date, gender, height, weight,
                  activity_level, health_goal, allergy, contact_email, updated_at
social_accounts   id, user_id(FK), provider, provider_user_id, email, created_at
medications       id, item_seq, entp_name, item_name, efcy_qesitm, use_method_qesitm,
                  atpn_warn_qesitm, atpn_qesitm, intrc_qesitm, se_qesitm,
                  deposit_method_qesitm, open_de, update_de, source, created_at, updated_at
user_medications  id, user_id(FK), medication_id(FK), created_at
foods             id, food_cd, food_nm_kr, food_cat*_nm, serving_size, item_report_no,
                  maker_nm, research_ymd, update_date, energy_kcal, carbohydrate_g,
                  protein_g, fat_g, sugars_g, sodium_mg, raw_payload, source, created_at, updated_at
diets             id, user_id(FK), diet_date, consumed_foods(JSON), current_medications(JSON),
                  created_at, updated_at
posts             id, user_id(FK), category, title, content, view_count, created_at, updated_at
post_comments     id, post_id(FK), user_id(FK), content, created_at
```

- 프로필 API 식별자: `email` 아닌 `userId` 사용 (소셜 계정 email null 대응)
- `contact_email`: 비밀번호 찾기·알림용. 사이트/네이버/구글 회원가입 시 자동 설정, 카카오는 직접 입력 (이메일 없을 수 있음)
- `user_profiles`는 첫 저장 시 INSERT, 이후 ON DUPLICATE KEY UPDATE
- 식품/약물 검색은 DB 스냅샷 기준이다. 데이터 적재는 `/api/admin/import/**`로 수동 실행한다.
- 식품/약물 상세 조회는 DB에 없으면 공공 API를 fallback으로 사용할 수 있다.
- `schema.sql` 하나로 전체 테이블을 생성한다. 보조 테이블 생성 SQL은 두지 않는다.

## 주요 API

| Method | URL | 설명 |
|---|---|---|
| POST | `/api/auth/signup` | 회원가입 |
| POST | `/api/auth/login` | 로그인 (userId·role 포함 응답) |
| POST | `/api/auth/logout` | 로그아웃 (Spring Security 처리) |
| GET | `/api/auth/verify?token=` | 사이트 회원가입 이메일 인증 |
| POST | `/api/auth/forgot-password` | 비밀번호 재설정 요청 (body: name, email) |
| POST | `/api/auth/reset-password` | 비밀번호 재설정 (body: token, newPassword) |
| POST | `/api/auth/naver/signup/confirm?token=` | 네이버 회원가입 확인 API |
| GET | `/api/user/me?userId=` | 프로필 조회 |
| PUT | `/api/user/me` | 프로필 수정 (body에 userId) |
| GET | `/api/foods/search?keyword=&page=&size=` | 식품 검색 |
| GET | `/api/foods/{foodId}` | 식품 상세 조회 |
| GET | `/api/foods/external/{foodCd}` | 식품 코드 기반 상세 조회 |
| GET | `/api/medications/search?itemName=&page=&size=` | 약품 검색 |
| GET | `/api/medications/{itemSeq}` | 약품 상세 조회 |
| GET | `/api/users/{userId}/medications` | 내 약 목록 |
| POST | `/api/users/{userId}/medications` | 내 약 등록 |
| DELETE | `/api/users/{userId}/medications/{userMedicationId}` | 내 약 삭제 |
| GET | `/api/diets/{userId}?date=` | 날짜별 식단 조회 |
| POST | `/api/diets/{userId}/foods` | 식단에 식품 추가 (body: date, foodId, time, quantity) |
| DELETE | `/api/diets/{userId}/foods/{entryId}?date=` | 식단 음식 항목 삭제 |
| POST | `/api/diets/{userId}/medications` | 식단에 약물 추가 |
| POST | `/api/diets/{userId}/medications/sync?date=` | 내 약 목록을 식단에 동기화 |
| GET | `/api/diets/{userId}/context?date=` | 식단/프로필 컨텍스트 문자열 |
| GET | `/api/posts?category=&page=&size=` | 게시글 목록 |
| GET | `/api/posts/{postId}` | 게시글 상세 |
| POST | `/api/posts` | 게시글 작성 (body에 userId) |
| PUT | `/api/posts/{postId}` | 게시글 수정 (body에 userId) |
| DELETE | `/api/posts/{postId}?userId=` | 게시글 삭제 |
| GET | `/api/posts/{postId}/comments` | 댓글 목록 |
| POST | `/api/posts/{postId}/comments` | 댓글 작성 (body에 userId, content) |
| DELETE | `/api/posts/{postId}/comments/{commentId}?userId=` | 댓글 삭제 |
| POST | `/api/admin/import/foods?size=` | 식품 공공 데이터 적재 |
| POST | `/api/admin/import/medications?size=` | 약물 공공 데이터 적재 |

## Spring Security (세션 기반, 1단계 골격)

- 비밀번호는 `BCryptPasswordEncoder`로 암호화 저장. 기존 평문은 로그인 성공 시 BCrypt로 자동 마이그레이션
- `POST /api/auth/login` 성공 시 `SecurityContext`를 세션에 저장 → `JSESSIONID` 쿠키 발급
- 접근 제어는 현재 `anyRequest().permitAll()` (기존 흐름 유지), 엔드포인트 보호는 다음 단계에서 강화
- 관리자 권한: `users.role`(USER|ADMIN)을 로그인 응답에 실어 프론트에서 `role === 'ADMIN'`으로 UI 노출. 서버측 인가는 아직 미적용 (사이트 로그인만 role 포함). 상세 [docs/ADMIN_ROLE.md](docs/ADMIN_ROLE.md)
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
