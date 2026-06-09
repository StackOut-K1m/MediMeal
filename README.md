# MediMeal

> 식단, 복약 루틴, 건강 프로필을 함께 관리하는 개인 건강 루틴 관리 서비스

---

## 기술 스택

| 영역 | 기술 |
|---|---|
| Frontend | Vue 3 (Composition API), Vite, JavaScript, Vue Router, Axios |
| Backend | Java 21, Spring Boot, Spring Security, MyBatis XML Mapper, Spring JDBC |
| Database | MySQL 8.0+ |
| Build | Maven (mvnw), npm |

---

## 현재 구현 기능

| 기능 | 설명 |
|---|---|
| 사이트 회원가입 / 로그인 | 이메일 인증 + 비밀번호 기반 |
| 소셜 로그인 / 회원가입 | 카카오 / 네이버 / 구글 OAuth |
| 로그아웃 | 세션 종료 |
| 비밀번호 재설정 | 이름 + 이메일 확인 후 재설정 링크 발송 |
| 내 정보 조회 | 이름, 이메일, 로그인 방식, 건강 정보 표시 |
| 내 정보 수정 | 닉네임, 전화번호, 인증 이메일, 생년월일, 성별, 키, 몸무게, 활동량, 목표, 알레르기 |
| 식품 검색 / 상세 | DB에 적재된 식품영양성분 스냅샷 검색, 식품 코드 상세 조회 |
| 약품 검색 / 상세 | DB에 적재된 e약은요 스냅샷 검색, 외부 API 상세 fallback |
| 내 약 관리 | 사용자별 복용 약물 등록 / 목록 조회 / 삭제 |
| 식단 스냅샷 | 날짜별 섭취 식품과 복용 약물을 JSON으로 저장 |
| 식단 음식 기록 | 날짜별 끼니(아침/점심/저녁/간식)·수량 음식 등록 / 삭제, 하루 영양 합계 표시 |
| 커뮤니티 게시판 | 카테고리별 게시글 목록 / 상세 / 작성 / 수정 / 삭제 / 댓글 |
| 관리자 권한 | `role`(USER / ADMIN) 기반 — 관리자는 커뮤니티 글·댓글 관리 |
| 데이터 적재 | 관리자용 수동 import API로 식품·약물 공공 데이터 upsert |

---

## 화면 미리보기

### 메인 화면

비로그인 상태에서는 MediMeal의 서비스 목적과 시작하기 / 로그인 진입 버튼을 제공합니다.

![메인 화면](docs/images/readme-home.png)

### 로그인 화면

사이트 계정 로그인과 카카오, 네이버, 구글 소셜 로그인을 제공합니다.

![로그인 화면](docs/images/readme-login.png)

### 회원가입 화면

사이트 계정 회원가입과 카카오, 네이버, 구글 소셜 회원가입을 선택할 수 있습니다.

![회원가입 화면](docs/images/readme-signup.png)

### 로그인 후 메인 화면

로그인 성공 후에는 계정 정보와 로그인 방식을 확인하고 로그아웃할 수 있습니다.

![로그인 후 메인 화면](docs/images/readme-home-logged-in.png)

### 내 정보 조회

사용자의 기본 정보, 건강 정보, 목표 설정 정보를 조회할 수 있습니다.

![내 정보 조회 화면](docs/images/readme-profile.png)

### 내 정보 수정

닉네임, 연락처, 인증 이메일, 생년월일, 성별, 키, 몸무게, 활동량, 건강 목표, 알레르기 정보를 수정할 수 있습니다.

![내 정보 수정 화면](docs/images/readme-profile-edit.png)

---

## 향후 예정 기능

- 챗봇 기반 자연어 기록 입력
- 식단 기록 UI 고도화
- 주간 / 월간 루틴 요약

---

## 실행 방법

백엔드를 먼저 실행한 후 프론트엔드를 실행합니다.

### 백엔드 (포트 8080)

```powershell
cd backend
.\mvnw spring-boot:run
```

### 프론트엔드 (포트 5173)

```powershell
cd frontend
npm install
npm run dev
```

---

## 데이터베이스

- **연결 정보**: `jdbc:mysql://localhost:3306/medimeal` (계정: `ssafy` / `ssafy`)
- **테이블**:
  - `users` — 사이트·소셜 사용자 통합 (소셜은 password NULL, `role` 컬럼: USER / ADMIN)
  - `user_profiles` — 선택적 프로필 정보 (users와 1:1, id FK)
  - `social_accounts` — 소셜 계정 연결 (provider + provider_user_id)
  - `foods` — 식품영양성분 API 응답 스냅샷
  - `medications` — e약은요 API 응답 스냅샷
  - `user_medications` — 사용자별 등록 약물
  - `diets` — 사용자별 날짜별 식품/약물 JSON 스냅샷
  - `posts` — 커뮤니티 게시글
  - `post_comments` — 게시글 댓글
- **신규 DB 설정**: `backend/src/main/resources/schema.sql` 실행
- **SQL 관리**: DAO는 `@Mapper` 인터페이스, SQL은 `backend/src/main/resources/mapper/*.xml`에 분리
- **데이터 적재**:
  - `POST /api/admin/import/foods?size=100`
  - `POST /api/admin/import/medications?size=100`

---

## 인증 흐름

- **사이트 회원가입**: `POST /api/auth/signup` → 인증 메일 발송 → `/api/auth/verify?token=...` → 사용자 생성
- **사이트 로그인**: `POST /api/auth/login` → 응답에 `userId`·`role` 포함 → `localStorage` 저장 (소셜 로그인은 아직 role 미포함)
- **소셜 로그인**: 백엔드 OAuth → `/?login=success&userId=...&provider=...` 리다이렉트 → `localStorage` 저장
- **비밀번호 재설정**: `POST /api/auth/forgot-password` → 재설정 링크 발송 → `/reset-password?token=...` → `POST /api/auth/reset-password`
- **식별자**: 모든 프로필 API는 `email` 대신 `userId` 사용 (소셜 계정 이메일 null 대응)

---

## 주요 API

| Method | URL | 설명 |
|---|---|---|
| POST | `/api/auth/signup` | 회원가입 |
| POST | `/api/auth/login` | 로그인 |
| POST | `/api/auth/logout` | 로그아웃 |
| GET | `/api/user/me?userId=` | 내 정보 조회 |
| PUT | `/api/user/me` | 내 정보 수정 |
| GET | `/api/foods/search?keyword=&page=&size=` | 식품 검색 |
| GET | `/api/foods/{foodId}` | 식품 상세 |
| GET | `/api/foods/external/{foodCd}` | 식품 코드 상세 |
| GET | `/api/medications/search?itemName=&page=&size=` | 약품 검색 |
| GET | `/api/medications/{itemSeq}` | 약품 상세 |
| GET | `/api/users/{userId}/medications` | 내 약 목록 |
| POST | `/api/users/{userId}/medications` | 내 약 등록 |
| DELETE | `/api/users/{userId}/medications/{userMedicationId}` | 내 약 삭제 |
| GET | `/api/diets/{userId}?date=` | 날짜별 식단 조회 |
| POST | `/api/diets/{userId}/foods` | 식품 추가 (body: date, foodId, time, quantity) |
| DELETE | `/api/diets/{userId}/foods/{entryId}?date=` | 식품 항목 삭제 |
| POST | `/api/diets/{userId}/medications` | 약물 추가 |
| GET | `/api/posts` | 게시글 목록 |
| GET | `/api/posts/{postId}` | 게시글 상세 |
| POST | `/api/posts` | 게시글 작성 |
| PUT | `/api/posts/{postId}` | 게시글 수정 |
| DELETE | `/api/posts/{postId}?userId=` | 게시글 삭제 |
| GET | `/api/posts/{postId}/comments` | 댓글 목록 |
| POST | `/api/posts/{postId}/comments` | 댓글 작성 |
| DELETE | `/api/posts/{postId}/comments/{commentId}?userId=` | 댓글 삭제 |
