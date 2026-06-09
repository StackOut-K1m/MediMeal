# MediMeal

> 식단, 복약 루틴, 건강 프로필을 함께 관리하는 개인 건강 루틴 관리 서비스

---

## 기술 스택

| 영역 | 기술 |
|---|---|
| Frontend | Vue 3 (Composition API), Vite, JavaScript, Vue Router, Axios |
| Backend | Java 21, Spring Boot, Spring Security (JWT 인증), MyBatis XML Mapper, Spring JDBC |
| Database | MySQL 8.0+ |
| Build | Maven (mvnw), npm |

---

## 현재 구현 기능

| 기능 | 설명 |
|---|---|
| 사이트 회원가입 / 로그인 | 이메일 인증 + 비밀번호 기반, 로그인 시 **JWT(access/refresh) 발급** |
| 소셜 로그인 / 회원가입 | 카카오 / 네이버 / 구글 OAuth, 로그인 시 JWT 발급 |
| JWT 인증 | access 토큰으로 API 인증, 만료 시 refresh 토큰으로 자동 재발급(rotation) |
| 로그아웃 | JWT 토큰 폐기 + 서버의 refresh 토큰 무효화 |
| 비밀번호 재설정 | 이름 + 이메일 확인 후 재설정 링크 발송 |
| 내 정보 조회 | 이름, 이메일, 로그인 방식, 건강 정보 표시 (**JWT 토큰의 userId로 본인만 조회**) |
| 내 정보 수정 | 닉네임, 전화번호, 인증 이메일, 생년월일, 성별, 키, 몸무게, 활동량, 목표, 알레르기 |
| 건강 커뮤니티 게시판 | 글 작성/수정/삭제, 카테고리(식단 공유·질문·후기·정보공유·잡담·오류/건의), 댓글, 조회수, 페이징 |
| 관리자 권한 | 관리자(ADMIN)는 모든 글·댓글 삭제 가능 (수정은 작성자 본인만). 관리자 지정은 DB에서 `role='ADMIN'` |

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

- 식단 기록 CRUD
- 약물 / 영양제 복용 관리
- 챗봇 기반 자연어 기록 입력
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
  - `users` — 사이트·소셜 사용자 통합 (소셜은 password NULL, `refresh_token`에 JWT refresh 저장, `role` 컬럼 USER/ADMIN)
  - `user_profiles` — 선택적 프로필 정보 (users와 1:1, id FK)
  - `social_accounts` — 소셜 계정 연결 (provider + provider_user_id)
  - `posts` — 커뮤니티 게시글 (작성자 user_id FK, 카테고리, 조회수)
  - `post_comments` — 게시글 댓글 (post_id·user_id FK)
- **신규 DB 설정**: `backend/src/main/resources/schema.sql` 실행
- **SQL 관리**: DAO는 `@Mapper` 인터페이스, SQL은 `backend/src/main/resources/mapper/*.xml`에 분리

---

## 인증 흐름 (JWT 기반)

- **사이트 회원가입**: `POST /api/auth/signup` → 인증 메일 발송 → `/api/auth/verify?token=...` → 사용자 생성
- **사이트 로그인**: `POST /api/auth/login` → 응답에 `userId` + `accessToken`/`refreshToken` + `role` 포함 → `localStorage` 저장
- **소셜 로그인**: 백엔드 OAuth → JWT 발급 → `/?login=success&userId=...&provider=...&accessToken=...&refreshToken=...` 리다이렉트 → `localStorage` 저장
- **API 인증**: 요청 시 `Authorization: Bearer <accessToken>` 헤더 첨부 (axios 인터셉터 자동), 401 시 `POST /api/auth/refresh`로 자동 재발급
- **로그아웃**: `POST /api/auth/logout` → 서버의 `refresh_token` NULL 처리 + 클라이언트 토큰 삭제
- **비밀번호 재설정**: `POST /api/auth/forgot-password` → 재설정 링크 발송 → `/reset-password?token=...` → `POST /api/auth/reset-password`
- **식별자**: 보호된 프로필 API는 클라이언트가 보낸 값이 아니라 **검증된 JWT 토큰의 userId**로 본인을 식별 (위변조 차단, 소셜 계정 이메일 null 대응)
- **관리자 권한**: 로그인 시 토큰에 `role`(USER/ADMIN)을 실어 발급. 게시글·댓글 삭제는 작성자 본인 또는 ADMIN만 허용. 관리자는 DB에서 `role='ADMIN'`으로 지정..
