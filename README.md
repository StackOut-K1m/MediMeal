# MediMeal

> 식단, 복약 루틴, 건강 프로필을 함께 관리하는 개인 건강 루틴 관리 서비스

MediMeal은 사용자의 식사 기록, 복약 루틴, 건강 프로필을 하나의 흐름으로 관리하기 위한 서비스입니다.  
현재는 서비스의 기반이 되는 **회원가입, 로그인/로그아웃, 세션 인증, 현재 사용자 조회, 프로필 조회/수정, 비밀번호 변경, 회원 탈퇴** 기능을 중심으로 구현되어 있으며, 이후 식단 기록, 복약 루틴, 챗봇 기반 기록 입력 기능으로 확장할 수 있는 구조를 목표로 합니다.

---

## 1. 프로젝트 개요

일반적인 식단 앱은 사용자가 무엇을 먹었는지에 집중하고, 복약 앱은 약을 먹었는지에 집중합니다. 하지만 실제 생활에서는 식사와 약 복용이 서로 연결되어 있습니다.

MediMeal은 식단, 복약, 건강 프로필을 함께 관리하여 사용자가 자신의 건강 루틴을 쉽게 확인하고 기록할 수 있도록 돕는 서비스입니다.

단, MediMeal은 의료 진단, 처방, 약물 추천을 제공하는 서비스가 아니라 **생활 기록과 루틴 관리를 보조하는 서비스**입니다.

---

## 2. 핵심 기능

### 현재 구현 기능

| 구분 | 기능 | 상태 |
|---|---|---|
| 사용자 인증 | 회원가입 | 구현 완료 또는 진행 중 |
| 사용자 인증 | 로그인 / 로그아웃 | 구현 완료 또는 진행 중 |
| 사용자 인증 | 세션 기반 인증 | 구현 완료 또는 진행 중 |
| 사용자 인증 | 현재 로그인 사용자 조회 | 구현 완료 또는 진행 중 |
| 프로필 관리 | 프로필 조회 / 수정 | 구현 완료 또는 진행 중 |
| 계정 관리 | 비밀번호 변경 | 구현 완료 또는 진행 중 |
| 계정 관리 | 회원 탈퇴 | 구현 완료 또는 진행 중 |
| DB 설계 | accounts / profiles 분리 설계 | 구현 완료 또는 진행 중 |

### 향후 확장 기능

| 구분 | 기능 | 상태 |
|---|---|---|
| 식단 관리 | 식단 기록 CRUD | 예정 |
| 복약 관리 | 약물 / 영양제 등록 | 예정 |
| 복약 관리 | 복약 루틴 설정 | 예정 |
| 복약 관리 | 오늘의 복약 체크 | 예정 |
| 기록 조회 | 날짜별 기록 조회 | 예정 |
| 챗봇 | 자연어 기반 식단 / 복약 기록 입력 | 예정 |
| 리포트 | 주간 / 월간 건강 루틴 요약 | 예정 |

---

## 3. 발표용 이미지 자료

이미지는 프로젝트 루트 기준 `md_img` 폴더에 저장합니다.

```text
medimeal
└── md_img
    ├── medimeal_database_erd.png
    ├── medimeal_system_architecture.png
    ├── medimeal_user_journey.png
    ├── medimeal_development_roadmap.png
    ├── medimeal_signup_flow.png
    └── medimeal_login_sequence.png
```

> 실제 이미지 파일명이 다르면, 아래 이미지 경로의 파일명만 현재 폴더에 있는 이름으로 수정하면 됩니다.

### 3-1. 데이터베이스 ERD

![MediMeal 데이터베이스 ERD](md_img/medimeal_database_erd.png)

`accounts`와 `profiles`를 1:1로 분리한 구조입니다.  
`accounts`는 로그인, 비밀번호, 상태, 권한 정보를 관리하고, `profiles`는 닉네임과 건강 프로필 정보를 관리합니다.

### 3-2. 시스템 아키텍처

![MediMeal 시스템 아키텍처](md_img/medimeal_system_architecture.png)

사용자는 브라우저에서 Vue 화면을 조작하고, 프론트엔드는 `/api` 요청을 Spring Boot 백엔드로 전달합니다. 백엔드는 RestController, Service Layer, DAO, MyBatis Mapper를 거쳐 MySQL 데이터베이스를 조회하거나 수정합니다.

### 3-3. 사용자 이용 흐름

![MediMeal 사용자 이용 흐름](md_img/medimeal_user_journey.png)

서비스 접속부터 회원가입, 로그인, 프로필 입력, 홈 화면 확인까지의 현재 구현 흐름과 향후 식단 기록, 복약 루틴, 챗봇 기록 입력, 루틴 요약 기능을 구분해 보여줍니다.

### 3-4. 개발 로드맵

![MediMeal 개발 로드맵](md_img/medimeal_development_roadmap.png)

MediMeal의 개발 단계를 사용자 기반 구축, 식단 및 복약 기록, 챗봇 및 개인화 단계로 나눈 로드맵입니다.

### 3-5. 회원가입 흐름

![MediMeal 회원가입 흐름](md_img/medimeal_signup_flow.png)

회원가입 시 계정 정보는 `accounts` 테이블에, 프로필 정보는 `profiles` 테이블에 분리 저장됩니다. 비밀번호는 평문이 아니라 BCrypt 해시로 저장되며, 회원가입 성공 후 자동 로그인 흐름으로 이어집니다.

### 3-6. 로그인 시퀀스

![MediMeal 로그인 시퀀스](md_img/medimeal_login_sequence.png)

로그인 요청이 `LoginView.vue`, `useAuth.ts`, `AuthRestController`, `AuthServiceImpl`, `AuthenticationManager`, `CustomUserDetailsService`, `AccountDao`, MyBatis, MySQL을 거쳐 인증 정보를 생성하고 프론트엔드의 `authUser` 상태에 저장되는 흐름입니다.

---

## 4. 기술 스택

| 영역 | 기술 |
|---|---|
| Frontend | Vue, Vite, TypeScript, Vue Router |
| Backend | Java, Spring Boot, Spring Security |
| Persistence | MyBatis |
| Database | MySQL |
| Build | Maven, npm |

---

## 5. 전체 시스템 구조

```text
User / Browser
    ↓
Vue + TypeScript Frontend
    ├── Vue Router
    └── useAuth.ts
    ↓ /api 요청
Spring Boot Backend
    ├── Spring Security
    ├── RestController
    ├── Service Layer
    ├── DAO
    └── MyBatis Mapper
    ↓
MySQL Database
    ├── accounts table
    └── profiles table
```

### 요청 흐름

```text
1. 사용자가 브라우저에서 Vue 화면을 조작
2. 프론트엔드가 /api 요청을 백엔드로 전달
3. Spring Boot가 요청을 RestController에서 수신
4. Service Layer가 비즈니스 로직 처리
5. DAO와 MyBatis Mapper가 SQL 실행
6. MySQL의 accounts/profiles 테이블 조회 또는 수정
7. 응답이 다시 프론트엔드로 반환
```

---

## 6. 프론트엔드 구조

```text
frontend/src
├── App.vue
├── main.ts
├── router
│   └── index.ts
├── composables
│   └── useAuth.ts
├── types
│   └── auth.ts
├── components
│   └── common
│       ├── AppHeader.vue
│       └── AppFooter.vue
└── views
    ├── MainView.vue
    ├── LoginView.vue
    ├── SignupView.vue
    ├── HomeView.vue
    └── ProfileView.vue
```

| 파일 | 역할 |
|---|---|
| `main.ts` | Vue 앱 생성 및 라우터 연결 |
| `App.vue` | 공통 레이아웃, 헤더, 본문, 푸터 배치 |
| `router/index.ts` | 페이지 라우팅 및 인증 가드 처리 |
| `useAuth.ts` | 로그인, 로그아웃, 회원가입, 내 정보 조회 API 호출 |
| `types/auth.ts` | 인증 관련 TypeScript 타입 정의 |
| `LoginView.vue` | 로그인 화면 |
| `SignupView.vue` | 회원가입 화면 |
| `HomeView.vue` | 로그인 사용자 정보 화면 |
| `ProfileView.vue` | 프로필 조회/수정, 비밀번호 변경, 탈퇴 화면 |

---

## 7. 백엔드 구조

```text
backend/src/main/java/com/medimeal/backend
├── BackendApplication.java
├── config
│   ├── AdminAccountInitializer.java
│   ├── MyBatisConfig.java
│   └── SecurityConfig.java
├── restcontroller
│   ├── AuthRestController.java
│   ├── ProfileRestController.java
│   ├── NumberRestController.java
│   └── GlobalRestExceptionHandler.java
├── model
│   ├── dao
│   ├── dto
│   └── service
└── domain
    └── user
```

| 패키지 | 역할 |
|---|---|
| `config` | 보안, MyBatis, 초기 관리자 계정 설정 |
| `restcontroller` | HTTP API 요청 처리 |
| `model.dao` | MyBatis Mapper 인터페이스 |
| `model.dto` | 요청/응답/DB 전달 객체 |
| `model.service` | 비즈니스 로직 처리 |
| `domain.user` | 사용자 컨텍스트 조회를 위한 도메인 구조 |

---

## 8. 데이터베이스 설계

현재 핵심 테이블은 `accounts`와 `profiles`입니다.

```text
accounts 1 ─── 1 profiles
```

`profiles.id`는 `accounts.id`를 외래키로 참조합니다.

### accounts

로그인과 권한에 필요한 계정 정보를 저장합니다.

| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | bigint | 계정 ID, PK, auto_increment |
| email | varchar(100) | 로그인 이메일, unique, not null |
| password | varchar(255) | BCrypt 해시 비밀번호 |
| oauth_provider | varchar(20) | LOCAL 또는 OAuth 제공자 |
| oauth_id | varchar(100) | OAuth 사용자 ID |
| status | varchar(20) | ACTIVE 또는 DELETED |
| role | varchar(30) | USER 또는 ADMIN |
| created_at | timestamp | 생성 시각 |
| updated_at | timestamp | 수정 시각 |

### profiles

사용자 프로필과 건강 정보를 저장합니다.

| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | bigint | PK, FK, accounts.id 참조 |
| nickname | varchar(100) | 사용자 닉네임 |
| gender | varchar(20) | 성별 |
| birth_date | date | 생년월일 |
| height | double | 키 |
| weight | double | 몸무게 |
| activity_level | varchar(30) | 활동량 |
| onboarding_completed | boolean | 온보딩 완료 여부 |
| created_at | timestamp | 생성 시각 |
| updated_at | timestamp | 수정 시각 |

### 계정과 프로필을 분리한 이유

- 로그인 정보와 건강 프로필 정보를 분리해 책임을 명확히 나눕니다.
- 인증과 권한 처리는 `accounts` 중심으로 관리합니다.
- 건강 정보와 향후 개인화 컨텍스트는 `profiles` 중심으로 확장합니다.
- 향후 식단, 복약, 챗봇 테이블이 추가되면 `accounts.id` 기준으로 사용자별 데이터를 연결할 수 있습니다.

---

## 9. 주요 API

| Method | URL | 설명 | 인증 |
|---|---|---|---|
| POST | `/api/auth/signup` | 회원가입 | 불필요 |
| POST | `/api/auth/login` | 로그인 | 불필요 |
| GET | `/api/auth/me` | 현재 로그인 사용자 조회 | 선택 |
| POST | `/api/auth/logout` | 로그아웃 | 선택 |
| GET | `/api/profile` | 프로필 조회 | 필요 |
| PUT | `/api/profile` | 프로필 수정 | 필요 |
| PUT | `/api/profile/password` | 비밀번호 변경 | 필요 |
| DELETE | `/api/profile` | 회원 탈퇴 | 필요 |
| GET | `/api/numbers` | 숫자 목록 조회 테스트 API | 필요 |
| POST | `/api/numbers` | 숫자 저장 테스트 API | 필요 |

---

## 10. 회원가입 흐름

```text
SignupView.vue
  ↓ handleSignup()
useAuth.ts
  ↓ signup()
POST /api/auth/signup
  ↓
AuthRestController.signup()
  ↓
AuthServiceImpl.signup()
  ↓
AccountDao.countByEmail(email)
  ↓
중복 이메일 확인
  ↓
PasswordEncoder로 비밀번호 BCrypt 암호화
  ↓
AccountDao.insert(account)
  ↓
ProfileDao.insert(profile)
  ↓
회원가입 성공
  ↓
useAuth.ts에서 login() 자동 호출
  ↓
HomeView.vue로 이동
```

### 회원가입 처리 포인트

- `accounts`에는 이메일, 비밀번호 해시, 계정 상태, 권한이 저장됩니다.
- `profiles`에는 닉네임과 건강 프로필 정보가 저장됩니다.
- 비밀번호는 평문이 아니라 BCrypt 해시로 저장됩니다.
- 회원가입 성공 후 자동 로그인됩니다.

---

## 11. 로그인 흐름

```text
LoginView.vue
  ↓ handleLogin()
useAuth.ts
  ↓ login()
POST /api/auth/login
  ↓
AuthRestController.login()
  ↓
AuthServiceImpl.login()
  ↓
AuthenticationManager.authenticate()
  ↓
CustomUserDetailsService.loadUserByUsername(email)
  ↓
AccountDao.selectByEmail(email)
  ↓
account.xml selectByEmail
  ↓
BCrypt 비밀번호 검증
  ↓
SecurityContextHolder에 인증 정보 저장
  ↓
AuthServiceImpl.findByEmail()
  ↓
AccountDao.selectAccountProfileByEmail(email)
  ↓
accounts와 profiles join 조회
  ↓
AuthResponse 반환
  ↓
프론트엔드 authUser 저장
  ↓
HomeView.vue로 이동
```

---

## 12. 로그인 상태 확인 흐름

라우터 이동 시 `router.beforeEach`가 실행되어 로그인 상태를 확인합니다.

```text
router.beforeEach()
  ↓
useAuth.loadMe()
  ↓
GET /api/auth/me
  ↓
AuthRestController.me()
  ↓
Authentication 확인
  ↓
AuthServiceImpl.findByEmail()
  ↓
AuthResponse 반환
```

인증이 필요한 `/home`, `/profile` 접근 시 로그인하지 않은 사용자는 `/login`으로 이동합니다.

---

## 13. 프로필 관리 흐름

### 프로필 조회

```text
ProfileView.vue
  ↓ loadProfile()
GET /api/profile
  ↓
ProfileRestController.findProfile()
  ↓
ProfileServiceImpl.findProfile()
  ↓
AccountDao.selectAccountProfileByEmail()
  ↓
accounts join profiles
  ↓
ProfileResponse 반환
```

### 프로필 수정

```text
ProfileView.vue
  ↓ saveProfile()
PUT /api/profile
  ↓
ProfileRestController.updateProfile()
  ↓
ProfileServiceImpl.updateProfile()
  ↓
ProfileDao.update()
  ↓
profiles 테이블 수정
```

---

## 14. 비밀번호 변경 흐름

```text
ProfileView.vue
  ↓ updatePassword()
PUT /api/profile/password
  ↓
ProfileRestController.updatePassword()
  ↓
ProfileServiceImpl.updatePassword()
  ↓
현재 비밀번호 BCrypt 검증
  ↓
새 비밀번호 BCrypt 암호화
  ↓
AccountDao.updatePassword()
```

---

## 15. 회원 탈퇴 흐름

```text
ProfileView.vue
  ↓ withdraw()
DELETE /api/profile
  ↓
ProfileRestController.withdraw()
  ↓
ProfileServiceImpl.withdraw()
  ↓
비밀번호 검증
  ↓
AccountDao.updateStatus()
  ↓
accounts.status = 'DELETED'
  ↓
프론트 로그아웃 처리
```

탈퇴 시 계정을 즉시 삭제하지 않고 `DELETED` 상태로 변경합니다.

---

## 16. 실행 방법

### 16-1. 백엔드 실행

```bash
cd backend
./mvnw spring-boot:run
```

Windows 환경에서 Maven Wrapper가 실행되지 않으면 다음 명령을 사용할 수 있습니다.

```bash
cd backend
mvn spring-boot:run
```

### 16-2. 프론트엔드 실행

```bash
cd frontend
npm install
npm run dev
```

프론트엔드 개발 서버 주소는 기본적으로 다음과 같습니다.

```text
http://localhost:5173
```

프론트엔드 개발 서버는 `/api` 요청을 백엔드 `http://localhost:8080`으로 프록시합니다.

---

## 17. 테스트용 관리자 계정

개발 DB 초기화 후 아래 관리자 계정을 사용할 수 있습니다.

```text
admin1@ssafy.com / admin
admin2@ssafy.com / admin
```

비밀번호는 DB에 평문이 아니라 BCrypt 해시로 저장해야 합니다.

---

## 18. 사용자 이용 흐름

```text
1. 서비스 접속
2. 회원가입
3. 로그인
4. 프로필 입력
   - 닉네임
   - 성별
   - 생년월일
   - 키
   - 몸무게
   - 활동량
5. 홈 화면에서 사용자 정보 확인
6. 식단 기록 등록 예정
7. 복약 루틴 관리 예정
8. 챗봇으로 자연어 기록 입력 예정
9. 주간/월간 건강 루틴 요약 예정
```

---

## 19. 개발 로드맵

### Phase 1. 사용자 기반 구축

상태: 현재 구현 완료 또는 진행 중

- 회원가입
- 로그인 / 로그아웃
- 세션 인증
- 현재 사용자 조회
- 프로필 조회 / 수정
- 비밀번호 변경
- 회원 탈퇴
- accounts / profiles DB 설계

### Phase 2. 식단 및 복약 기록

상태: 다음 개발 예정

- 식단 기록 CRUD
- 약물 / 영양제 등록
- 복약 루틴 설정
- 오늘의 복약 체크
- 날짜별 기록 조회

### Phase 3. 챗봇 및 개인화

상태: 고도화 예정

- 자연어 기반 식단 / 복약 기록 입력
- 챗봇 기록 확인
- 사용자 프로필 기반 응답
- 오늘의 루틴 안내
- 주간 / 월간 리포트

---

## 20. 발표에서 강조할 점

- **계정과 프로필 분리**  
  인증 정보와 건강 정보를 분리해 확장성과 보안성을 높였습니다.

- **세션 기반 인증**  
  브라우저 기반 서비스에서 로그인 상태를 안정적으로 관리할 수 있습니다.

- **MVP 우선 구현**  
  식단, 복약, 챗봇 기능의 기반이 되는 사용자 계정과 프로필 컨텍스트를 먼저 구현했습니다.

- **확장 가능한 구조**  
  향후 식단, 복약, 챗봇 테이블이 추가되면 `accounts.id`를 기준으로 사용자별 건강 데이터를 연결할 수 있습니다.

- **서비스 범위 명확화**  
  의료 진단이나 처방이 아니라 생활 기록과 루틴 관리 보조에 집중합니다.

---

## 21. 관련 문서

```text
docs
├── planning.md
├── user-guide.md
├── system-flow.md
└── db-schema.md
```

| 문서 | 설명 |
|---|---|
| `docs/planning.md` | 서비스 기획안 |
| `docs/user-guide.md` | 사용자 설명서 |
| `docs/system-flow.md` | 시스템 흐름 문서 |
| `docs/db-schema.md` | DB 스키마 문서 |
