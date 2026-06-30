# CLAUDE.md

이 파일은 Claude Code(claude.ai/code)가 이 레포지토리에서 작업할 때 참고하는 가이드입니다.

> 현재 상태와 작업 규칙은 `AGENTS.md`를 우선합니다.

## 프로젝트 개요

MediMeal은 개인 건강 루틴 관리 플랫폼(식단·약·건강 기록)입니다.
- **구현 완료**: 회원 인증(사이트 + 카카오/네이버/구글 OAuth), 세션 기반 접근 제어, 관리자 role 인가, 내 정보 조회/수정, 프로필 이미지, 비밀번호 재설정/변경, 회원 탈퇴, 식품·약품 검색 및 데이터 적재, 내 식품·내 약 등록, 정기 식품·복약 설정, 알림, 날짜별 식단 JSON 스냅샷, 끼니별 음식 기록, 복약 기록, KDRIs 기반 영양 목표, 건강 대시보드, 확인형 자연어 챗봇, 커뮤니티
- **팀 구성**: 팀장 이한호(인증·프로필·기록·메인 화면), 팀원 김재원(식품·약품·챗봇·커뮤니티)
- **향후 보완**: 핵심 서비스 회귀 테스트 확대, 대형 화면 컴포넌트 추가 분리, 운영 환경용 인증값 관리 강화

> 설계 산출물은 `docs/설계문서/`, 발표 산출물은 `docs/ppt/`를 참고하세요.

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
    controller/   AuthRestController.java        — 회원가입·로그인·세션 조회·비밀번호 재설정/변경 (응답에 userId 포함)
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
    controller/   UserController.java             — GET/PUT /api/user/me (userId 기반), 프로필 이미지, 회원 탈퇴
                  NutritionGoalController.java    — GET/PUT /api/users/{userId}/nutrition-goal (영양 목표 조회·직접 설정)
    service/      UserService.java
                  NutritionGoalService.java       — KDRIs 기반 자동 추천(EER+PA+AMDR, 목표별 가감) + override 병합
    dao/          UserDao.java                    — @Mapper, users 테이블 (insert는 UserInsert로 생성 id 회수, findRoleByEmail로 role 조회)
                  UserProfilesDao.java            — @Mapper, user_profiles upsert·initContactEmail·findTargets/updateTargets
    dto/          UserProfileResponse, UpdateProfileRequest, UserInsert(생성키용)
                  NutritionGoalRequest, NutritionGoalResponse(custom 플래그 포함)
  food/
    controller/   FoodController.java             — 식품 검색·상세 조회
                  UserFoodController.java         — 내 식품 목록/등록/삭제 + 정기 식품 일정 수정·해제(/foods/{userFoodId}/schedule)
    service/      FoodService.java                — DB 정규화 검색 + 외부 API 상세 fallback, 내 식품·정기 일정 등록/수정/해제
                  FoodApiClient.java              — 식품영양성분 공공 API 호출
                  FoodImportService.java          — foods 테이블 upsert 적재
    dao/          FoodDao.java                    — foods/user_foods 조회·등록·삭제·정기 일정 갱신
    dto/          FoodApiResponse, FoodSnapshot, FoodSearchResponse, FoodDetailResponse 등
                  RegisterUserFoodRequest(일정 필드 포함), UpdateFoodScheduleRequest, UserFoodRow(meal_times JSON)
  medication/
    controller/   MedicationController.java       — 약품 검색·상세·내 약 등록/삭제
    service/      MedicationService.java          — DB 검색 + 외부 API 상세 fallback
                  MedicationApiClient.java        — e약은요 공공 API 호출
                  MedicationImportService.java    — medications 테이블 upsert 적재
    dao/          MedicationDao.java
    dto/          MedicationSnapshot, MedicationSearchResponse, UserMedicationResponse 등
  diet/
    controller/   DietController.java             — 날짜별 식단 조회·음식/약물 추가·수정·삭제·동기화·context
    service/      DietService.java                — 음식 add/update/delete, 약물 add/update/delete, 정기 식품·복약 동기화
                  DietJsonService.java, DietContextBuilder.java
    client/       FoodServiceDietClient.java      — FoodService로 실제 음식 영양 스냅샷 조회
                  MedicationServiceDietClient.java · UserServiceDietClient.java
    dao/          DietDao.java
    dto/          DietResponse, DietRow, DietJsonEntry, AddDietFoodRequest, AddDietMedicationRequest 등
  community/
    controller/   CommunityController.java        — 게시글·댓글 REST API
    service/      PostService.java                — 게시글/댓글 검증과 작성자 확인
    dao/          PostDao.java, CommentDao.java
    dto/          PostCreateRequest, PostDetail, PostSummary, CommentResponse 등
  admin/
    controller/   AdminImportController.java      — 식품/약물 공공 데이터 수동 적재
  notification/
    controller/   NotificationController.java     — 알림 목록·설정·읽음 처리
    service/dao/  NotificationService/Dao.java    — 정기 식품·복약 알림 생성·조회
global/
  config/         SecurityConfig.java            — SecurityFilterChain, PasswordEncoder(BCrypt), ADMIN 권한
  security/       UserIdAuthorizationFilter.java — 세션 userId와 요청 userId 비교
  exception/      GlobalExceptionHandler.java    — IllegalArgumentException → HTTP 400 (@RestControllerAdvice)

resources/mapper/  UserMapper.xml · UserProfilesMapper.xml · SocialAccountMapper.xml
                   FoodMapper.xml · MedicationMapper.xml · DietMapper.xml
                   PostMapper.xml · CommentMapper.xml
```

### 프론트엔드 구조

`frontend/src/`

```
router/index.js               — 라우트: / · /login · /forgot-password · /reset-password · /profile · /profile/edit · /account/edit · /diet · /community/* (비로그인 가드)
composables/
  useAuth.js                  — 모듈 싱글턴: currentUser(userId 포함), setCurrentUser, logout, updateName
  useProfile.js               — 모듈 싱글턴: profile, fetchProfile(userId), saveProfile(userId, data)
  useCommunity.js             — 게시글 목록/상세/댓글 상태 공유
api/
  authApi.js                  — /api/auth/* (fetch 기반), requestPasswordReset, resetPassword 포함
  userApi.js                  — /api/user/me (axios 기반)
  foodApi.js                  — 식품 검색·상세·내 식품 관리·정기 식품 일정(updateFoodSchedule/clearFoodSchedule)
  medicationApi.js            — 약품 검색·상세·내 약/정기 복용 관리
  dietApi.js                  — 날짜별 식단 조회·음식/약물 추가·수정·삭제·동기화
  communityApi.js             — 게시글·댓글 API
  nutritionApi.js             — 영양 목표 조회/저장 (/api/users/{userId}/nutrition-goal)
  dashboardApi.js             — 대시보드 조회·AI 식단 분석 생성
  chatApi.js                  — 확인형 자연어 챗봇
  notificationApi.js          — 알림 목록·설정·읽음 처리
utils/
  nutritionGoal.js            — KDRIs 기반 영양 추천 계산(백엔드 NutritionGoalService 미러, profile/edit 실시간 미리보기용)
views/
  HomeView.vue                — OAuth 리다이렉트 쿼리 파싱 → localStorage 저장
  LoginView.vue               — 사이트 로그인/회원가입 + 소셜 버튼 + 비밀번호 찾기 링크
  ForgotPasswordView.vue      — 비밀번호 재설정 요청 (이름+이메일 입력)
  ResetPasswordView.vue       — 새 비밀번호 입력 (?token= 쿼리 파라미터 사용)
  ProfileView.vue             — 내 정보 조회 (섹션별 카드 레이아웃, 하루 영양 목표 카드)
  ProfileEditView.vue         — 내 정보 수정 페이지 (/profile/edit) — 히어로에 단계 점 인디케이터 표시
  AccountEditView.vue         — 계정 정보 관리(비밀번호 확인·변경, 회원 탈퇴)
  FoodView.vue                — 식품 검색, 최근 기록, 자주 먹는 음식, 식단 추가(추가 날짜 선택), 정기 식품 등록 모달
  MedicationView.vue          — 약품 검색, 오늘 복약 추가(추가 날짜 선택), 자주 복용/정기 복용 등록
  DietView.vue                — 날짜별 끼니(아침/점심/저녁/간식)·수량·메모 음식 등록/삭제, 하루 영양 합계, 복약 기록 표시
  CommunityView.vue           — 게시판 목록
  PostDetailView.vue          — 게시글 상세·댓글
  PostEditView.vue            — 게시글 작성·수정
components/
  common/                     — AppSidebar.vue, AppTopbar.vue, ChatWidget.vue, AlertModal.vue, AppIcon.vue,
                                AppNotificationCenter.vue, AppDatePicker.vue, RoundedSelect.vue, AppFooter.vue
  dashboard/                  — DashboardHome.vue
  profile/                    — ProfileEditForm.vue
                                ProfileImageCropModal.vue
    ProfileEditForm.vue       — 프로필 수정 폼 (props + emit) — 기본·건강·목표·영양추천 4단계 좌우 슬라이드(드래그·점 이동), 4단계는 KDRIs 추천 실시간 미리보기
```

### 인증 흐름

- **사이트 회원가입**: `POST /api/auth/signup` → 인증 메일 발송 → `/api/auth/verify?token=` → 사용자 생성
- **사이트 로그인**: `POST /api/auth/login` → 응답에 `userId`·`role` 포함 → SecurityContext 세션 저장 + `JSESSIONID` 발급, 프론트는 UI 복원용으로 localStorage 저장
- **소셜 로그인**: 백엔드 OAuth 처리 → `/?login=success&userId=...&provider=...&name=...` 리다이렉트 → `HomeView`가 파싱 후 `localStorage` 저장
- **비밀번호 재설정**: `POST /api/auth/forgot-password` (이름+이메일) → 재설정 링크 메일 발송 → `/reset-password?token=` → `POST /api/auth/reset-password` → `/login?passwordReset=success`
  - 사이트 계정 전용 (소셜 계정은 비밀번호 없음)
  - 토큰 유효시간 30분, in-memory 저장
- **식별자 원칙**: 프로필 API는 email 대신 `userId` 사용 (카카오 등 email null 계정 대응)
- **사용자별 보호**: 세션 principal의 `userId`와 요청 path/query의 `userId`를 비교해 다른 사용자 데이터 접근을 차단한다.

### Spring Security (세션 기반)

- **비밀번호**: `BCryptPasswordEncoder`로 암호화 저장. 회원가입/비밀번호 재설정 시 암호화
- **자동 마이그레이션**: 기존 평문 비밀번호는 로그인 성공 시 BCrypt로 자동 재저장 (`AuthService.passwordMatches`)
- **세션 생성**: `POST /api/auth/login` 성공 시 `SecurityContext`를 세션에 저장 → `JSESSIONID` 쿠키 발급
- **접근 제어**: OAuth, 로그인/회원가입/인증/비밀번호 재설정, 식품·약품 검색/상세, 게시글 조회만 공개하고 그 외 요청은 `anyRequest().authenticated()`로 보호
- **사용자별 인가**: `UserIdAuthorizationFilter`가 요청 path/query의 userId와 세션 userId를 비교해 다른 사용자 데이터 접근을 403으로 차단
- **관리자 인가**: `/api/admin/**`는 `hasRole("ADMIN")`으로 서버측 권한 검사
- **CSRF**: REST + SPA 구조이므로 비활성화
- **소셜 로그인 경로**: 커스텀 OAuth(`/oauth2/**`, `/login/oauth2/**`)는 `spring-security-oauth2-client` 미사용으로 충돌 없음 (Spring Security가 점유하지 않음)

### 데이터베이스 테이블

```
users             — id, email(nullable), password(nullable), name, role(USER|ADMIN), profile_image_url, created_at
user_profiles     — id(FK→users.id), nickname, phone, birth_date, gender, height, weight, target_weight,
                    activity_level, health_goal, allergy, contact_email,
                    target_calories/target_carbohydrate/target_protein/target_fat/target_sodium(영양 목표 직접 설정값, NULL이면 자동 계산), updated_at
social_accounts   — id, user_id(FK), provider, provider_user_id, email, created_at
weight_records    — 사용자별 날짜 체중 이력
foods             — 식품영양성분 API 스냅샷 (검색·식단 기록에 쓰는 핵심 영양 컬럼만 보존)
user_foods        — 사용자별 자주 먹는 식품 목록 + 정기 식품 일정(quantity, start_date, end_date, interval_days, meal_times JSON)
medications       — e약은요 API 스냅샷
user_medications  — 사용자별 등록 약물, 복용량·메모, 정기 복용 설정
recent_foods      — 사용자별 최근 사용 식품 (수량·단위별 누적)
recent_medications— 사용자별 최근 사용 약 (복용량별 누적)
diets             — 사용자별 날짜별 식품/약물 JSON 스냅샷
notifications     — 정기 식품·복약 사이트 내 알림
notification_settings — 알림 시간대·보관 기간 설정
dashboard_ai_advices  — 요청 시 생성한 AI 식단 분석 캐시(입력 해시·일자별)
posts             — 커뮤니티 게시글
post_comments     — 게시글 댓글
```

- `user_profiles`는 첫 수정 저장 시 INSERT, 이후 UPDATE (`ON DUPLICATE KEY UPDATE`)
- `contact_email`: 비밀번호 찾기·알림용. 사이트/네이버/구글 회원가입 시 자동 설정, 카카오는 직접 입력 (이메일 없을 수 있음)
- OAuth·메일·공공 API·GMS 인증값은 환경 변수 또는 실행 환경 비밀값으로 주입한다.
- `frontend.reset-password-uri`: 비밀번호 재설정 링크 기본 URL (`http://localhost:5173/reset-password`)
- 신규 환경은 전체 초기 스키마 `backend/src/main/resources/schema.sql` 하나만 실행한다.
- 운영 중인 기존 DB는 `schema.sql`을 다시 돌리지 말고(데이터 삭제됨), `backend/src/main/resources/scripts/*.sql`의 증분 마이그레이션·시드 스크립트를 필요한 것만 1회씩 실행한다. (예: `drop_unused_food_columns_2.sql` — 미사용 식품 컬럼 제거)
- 식품/약물 검색은 DB 스냅샷 기준이며, `/api/admin/import/foods`, `/api/admin/import/medications`로 공공 데이터를 수동 적재한다.
- 식품 검색은 정규화 이름·기초 식품 여부·검색 우선순위를 사용하고, 약품 검색은 이름 기준 DB 조회를 사용한다.

### 주요 API 엔드포인트

| Method | URL | 설명 |
|---|---|---|
| POST | `/api/auth/signup` | 회원가입 |
| POST | `/api/auth/login` | 로그인 (응답: userId·role 포함) |
| POST | `/api/auth/logout` | 로그아웃 |
| GET | `/api/auth/me` | 현재 세션 사용자 조회 |
| GET | `/api/auth/verify?token=` | 사이트 회원가입 이메일 인증 |
| POST | `/api/auth/forgot-password` | 비밀번호 재설정 요청 (body: name, email) |
| POST | `/api/auth/reset-password` | 비밀번호 재설정 (body: token, newPassword) |
| POST | `/api/auth/verify-password` | 현재 비밀번호 확인 |
| POST | `/api/auth/change-password` | 비밀번호 변경 |
| POST | `/api/auth/naver/signup/confirm?token=` | 네이버 회원가입 확인 API |
| GET | `/api/user/me?userId=` | 프로필 조회 |
| PUT | `/api/user/me` | 프로필 수정 (body: userId) |
| PUT | `/api/user/me/profile-image` | 프로필 이미지 업로드 |
| DELETE | `/api/user/me/profile-image` | 프로필 이미지 삭제 |
| DELETE | `/api/user/me` | 회원 탈퇴 |
| GET | `/api/users/{userId}/nutrition-goal` | 하루 영양 목표 조회 (직접 설정값 우선, 없으면 KDRIs 자동 계산) |
| PUT | `/api/users/{userId}/nutrition-goal` | 하루 영양 목표 직접 설정 |
| GET | `/api/foods/search` | 식품 검색 |
| GET | `/api/foods/{foodId}` | 식품 상세 |
| GET | `/api/foods/external/{foodCd}` | 식품 코드 기반 상세 |
| GET/POST/DELETE | `/api/users/{userId}/foods` | 내 식품 목록/등록(일정 포함)/삭제 |
| PUT/DELETE | `/api/users/{userId}/foods/{userFoodId}/schedule` | 정기 식품 일정 수정/해제 |
| GET | `/api/medications/search` | 약품 검색 |
| GET | `/api/medications/{itemSeq}` | 약품 상세 |
| GET/POST/PUT/DELETE | `/api/users/{userId}/medications` | 내 약 목록/등록/삭제·정기 복용 설정 |
| GET/POST/PUT/DELETE | `/api/diets/**` | 날짜별 식단 조회·음식/약물 추가·수정·삭제·최근 기록·동기화 |
| GET/POST/PUT/DELETE | `/api/posts/**` | 게시글·댓글 |
| GET | `/api/users/{userId}/dashboard` | 건강 대시보드 |
| POST | `/api/chat` | 기록 기반 챗봇 |
| GET/PUT/DELETE | `/api/users/{userId}/notifications/**` | 알림 목록·설정·읽음 처리 |
| POST | `/api/admin/import/foods` | 식품 데이터 적재 |
| POST | `/api/admin/import/medications` | 약물 데이터 적재 |

## 코드 수정 규칙

- 요청받은 내용만 수정한다 — 관련 없는 리팩토링, 이름 변경, 포맷팅, 파일 구조 변경 금지.
- 수정은 문제 해결에 필요한 최소 범위만.
- 명시적으로 요청하지 않은 기능 추가, UI 변경, 성능 개선 금지.
- 대규모 변경이 필요하다고 판단되면 코드 수정 전에 계획과 영향 범위를 먼저 설명한다.
- 전체 파일 재작성 금지.
