# MediMeal

> 식단, 복약 루틴, 건강 프로필을 함께 관리하는 개인 건강 루틴 관리 서비스

---

## 기술 스택

| 영역 | 기술 |
|---|---|
| Frontend | Vue 3 (Composition API), Vite, JavaScript, Vue Router, Axios |
| Backend | Java 21, Spring Boot, Spring JDBC |
| Database | MySQL 8.0+ |
| Build | Maven (mvnw), npm |

---

## 현재 구현 기능

| 기능 | 설명 |
|---|---|
| 사이트 회원가입 / 로그인 | 이메일 + 비밀번호 기반 |
| 소셜 로그인 / 회원가입 | 카카오 / 네이버 / 구글 OAuth |
| 로그아웃 | 세션 종료 |
| 내 정보 조회 | 이름, 이메일, 로그인 방식, 건강 정보 표시 |
| 내 정보 수정 | 닉네임, 전화번호, 인증 이메일, 생년월일, 성별, 키, 몸무게, 활동량, 목표, 알레르기 |
| 서버 / DB 상태 확인 | `/api/health` |

## 향후 예정 기능

- 비밀번호 찾기 (인증 이메일 발송)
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
  - `users` — 사이트·소셜 사용자 통합 (소셜은 password NULL)
  - `user_profiles` — 선택적 프로필 정보 (users와 1:1, id FK)
  - `social_accounts` — 소셜 계정 연결 (provider + provider_user_id)
- **신규 DB 설정**: `backend/src/main/resources/schema.sql` 실행
- **기존 DB 마이그레이션**: `backend/src/main/resources/migration_add_profile_fields.sql` 실행

---

## 인증 흐름

- **사이트 로그인**: `POST /api/auth/login` → 응답에 `userId` 포함 → `localStorage` 저장
- **소셜 로그인**: 백엔드 OAuth → `/?login=success&userId=...&provider=...` 리다이렉트 → `localStorage` 저장
- **식별자**: 모든 프로필 API는 `email` 대신 `userId` 사용 (소셜 계정 이메일 null 대응)
