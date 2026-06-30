<div align="center">

# 🥗 MediMeal

### 식단 · 복약 · 건강 기록을 한 곳에서 관리하는 개인 건강 루틴 플랫폼

KDRIs 기반 맞춤 영양 목표와 AI 식단 분석으로 매일의 건강 루틴을 기록하고 관리합니다.

<br/>

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-Session-6DB33F?logo=springsecurity&logoColor=white)
![MyBatis](https://img.shields.io/badge/MyBatis-XML%20Mapper-C20B0B)
![Vue.js](https://img.shields.io/badge/Vue.js-3-4FC08D?logo=vuedotjs&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-Build-646CFF?logo=vite&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)

</div>

---

## 📑 목차

1. [프로젝트 소개](#-프로젝트-소개)
2. [주요 기능](#-주요-기능)
3. [시스템 아키텍처](#-시스템-아키텍처)
4. [기술 스택](#-기술-스택)
5. [프로젝트 구조](#-프로젝트-구조)
6. [시작하기](#-시작하기)
7. [데이터베이스](#-데이터베이스)
8. [인증 흐름](#-인증-흐름)
9. [API 명세](#-api-명세)
10. [프로젝트 문서](#-프로젝트-문서)
11. [팀 구성](#-팀-구성)

---

## 🎯 프로젝트 소개

현대인은 식단 관리 앱, 복약 알림 앱, 건강 기록 앱을 따로 사용합니다. 하지만 **무엇을 먹었는지**, **어떤 약을 복용 중인지**, **영양 섭취가 목표에 맞는지**는 서로 떨어뜨려 볼 수 없는 정보입니다.

**MediMeal**은 이 세 가지를 하나의 흐름으로 통합합니다.

- 📅 **날짜별로** 끼니별 식단과 복약을 함께 기록하고
- 🎯 **개인 신체 정보(KDRIs)** 기반으로 하루 영양 목표를 자동 산출하며
- 📊 **대시보드**에서 섭취 추이·목표 달성률·복약 완료 여부를 한눈에 확인하고
- 🤖 **AI 식단 분석**과 **자연어 챗봇**으로 개인 맞춤 피드백을 받습니다.

> 식품영양성분 · e약은요 공공 데이터를 기반으로 검색하며, 카카오·네이버·구글 소셜 로그인을 지원합니다.

---

## ✨ 주요 기능

| 분류 | 기능 | 설명 |
|---|---|---|
| **인증** | 회원가입 / 로그인 | 이메일 인증 기반 가입, BCrypt 암호화, Spring Security 세션 인증 |
| | 소셜 로그인 | 카카오 / 네이버 / 구글 OAuth 연동 |
| | 계정 관리 | 비밀번호 재설정·변경, 현재 비밀번호 확인, 회원 탈퇴 |
| **프로필** | 내 정보 관리 | 신체 정보·활동량·건강 목표·알레르기 조회 및 수정, 프로필 이미지 업로드 |
| | 영양 목표 | KDRIs(EER·PA·AMDR) 기반 칼로리·탄·단·지·나트륨 자동 추천 + 직접 설정 |
| **식품** | 검색 / 상세 | 정규화 ngram 검색, 공공 API fallback 상세 조회 |
| | 내 식품 / 정기 식품 | 즐겨찾기 등록, 기간·반복·끼니 정기 일정 설정 |
| **약품** | 검색 / 상세 | e약은요 스냅샷 검색, 효능·용법·주의·상호작용·부작용 |
| | 내 약 / 정기 복용 | 복용량·시간·메모 등록, 정기 복용 일정 설정 |
| **기록** | 날짜별 식단 | 끼니(아침/점심/저녁/간식)·수량·메모 기록, 하루 영양 합계 |
| | 복약 기록 | 날짜별 복약 등록·동기화, 당일·정기 복약 완료 ON/OFF |
| **분석** | 건강 대시보드 | 영양·체중·복약 루틴 요약, 최근 변화, 익명 비교 |
| | AI 식단 조언 | 요청 시 식단 데이터 기반 AI 분석 (입력 해시·일자별 캐시) |
| | 챗봇 | 개인 기록 조회 + 확인형 식단·복약·프로필 변경 |
| **커뮤니티** | 게시판 | 카테고리별 게시글·댓글 CRUD |
| **알림** | 정기 루틴 알림 | 정기 식품·복약 알림, 알림 시간대 설정, 읽음 처리 |
| **관리자** | 권한 / 데이터 적재 | Spring Security `ADMIN` 권한 기반 공공 데이터 수동 import |

---

## 🏗 시스템 아키텍처

```mermaid
flowchart LR
    U([사용자]) --> FE["Vue 3 SPA<br/>:5173"]
    FE -->|/api 프록시| BE["Spring Boot REST API<br/>:8080"]
    BE --> SVC["Service Layer"]
    SVC --> DAO["DAO @Mapper<br/>+ MyBatis XML"]
    DAO --> DB[("MySQL<br/>medimeal")]
  BE -. OAuth .-> OAUTH["카카오 · 네이버 · 구글"]
    SVC -. 데이터 적재/조회 .-> PUB["공공 API<br/>식품영양성분 · e약은요"]
    SVC -. 인증/재설정 메일 .-> MAIL["SMTP"]
    SVC -. 챗봇/식단 분석 .-> AI["SSAFY GMS<br/>OpenAI-compatible API"]
```

**데이터 흐름**

```
브라우저 (Vue SPA) → /api/* (Vite 프록시) → Spring Boot @RestController
  → Service → DAO(@Mapper) → MyBatis XML Mapper → MySQL
```

- DTO는 일반 Java 클래스/record, 서비스·컨트롤러는 생성자 주입 사용
- `map-underscore-to-camel-case`로 snake_case 컬럼 ↔ camelCase 필드 자동 매핑
- 외부 공공 API는 DB 스냅샷으로 적재 후 조회하여 응답 지연·호출 제한 완화
- AI 기능은 Spring AI ChatClient로 GMS의 OpenAI 호환 API를 호출하며, 챗봇은 확인형 변경 흐름, 대시보드는 입력 해시 캐시를 사용

---

## 🛠 기술 스택

| 영역 | 기술 |
|---|---|
| **Frontend** | Vue 3 (Composition API), Vue Router, Axios, Vite — 순수 JavaScript |
| **Backend** | Java 21, Spring Boot, Spring Security(세션 기반), MyBatis(XML Mapper), Spring JDBC |
| **Database** | MySQL 8.0+ (utf8mb4, ngram FULLTEXT 인덱스) |
| **인증/연동** | BCrypt, OAuth(카카오·네이버·구글), SMTP 메일, 공공 데이터 API, SSAFY GMS(OpenAI-compatible) |
| **Build / Tooling** | Maven (mvnw), npm / Vite |

---

## 📂 프로젝트 구조

```
medimeal/
├── backend/                         # Spring Boot (Java 21)
│   └── src/main/
│       ├── java/com/medimeal/backend/
│       │   ├── domain/              # 도메인별 패키지 (controller·service·dao·dto)
│       │   │   ├── auth/  social/  user/  food/  medication/
│       │   │   ├── diet/  dashboard/  chat/  community/
│       │   │   ├── notification/  admin/
│       │   └── global/              # config(SecurityConfig)·exception
│       └── resources/
│           ├── mapper/*.xml         # MyBatis SQL 매퍼
│           ├── scripts/*.sql        # 마이그레이션·시드 스크립트
│           └── schema.sql           # 전체 초기 스키마
├── frontend/                        # Vue 3 + Vite
│   └── src/
│       ├── views/                   # 페이지 컴포넌트
│       ├── components/              # 공통·대시보드·프로필 컴포넌트
│       ├── composables/             # 상태 공유 (useAuth·useProfile 등)
│       ├── api/                     # API 클라이언트
│       └── router/                  # 라우트 정의
└── docs/                            # 설계 문서 및 가이드
```

---

## 🚀 시작하기

### 사전 요구사항

- **JDK 21+**, **Node.js 18+**, **MySQL 8.0+**
- OAuth·메일·공공 API·GMS 인증값은 `application-local.properties` 또는 환경 변수로 주입합니다.
- 로컬 키 파일은 `backend/src/main/resources/application-local.properties.example`을 복사해 만들고, 실제 키를 채워 사용합니다. `application-local.properties`는 Git에 커밋하지 않습니다.

### 1. 데이터베이스 준비

```sql
-- backend/src/main/resources/schema.sql 실행 (DB·테이블 생성)
SOURCE backend/src/main/resources/schema.sql;
```

### 2. 백엔드 실행 (`:8080`)

```powershell
cd backend
.\mvnw spring-boot:run
```

### 3. 프론트엔드 실행 (`:5173`)

```powershell
cd frontend
npm install
npm run dev
```

> ⚠️ 반드시 **백엔드(:8080) → 프론트엔드(:5173)** 순서로 실행합니다. (Vite가 `/api`를 `:8080`으로 프록시)

### 4. 공공 데이터 적재 (관리자)

```http
POST /api/admin/import/foods?size=100
POST /api/admin/import/medications?size=100
```

---

## 🗄 데이터베이스

- **연결 정보**: `jdbc:mysql://localhost:3306/medimeal` (계정: `ssafy` / `ssafy`)
- **신규 설정**: `backend/src/main/resources/schema.sql` 1개 실행
- **SQL 관리**: DAO는 `@Mapper` 인터페이스, SQL은 `resources/mapper/*.xml`에 분리

| 테이블 | 설명 |
|---|---|
| `users` | 사이트·소셜 통합 사용자 (소셜은 password NULL, `role`: USER/ADMIN) |
| `user_profiles` | 선택적 프로필 (users와 1:1) + 영양 목표 직접 설정값(`target_*`) |
| `social_accounts` | 소셜 계정 연결 (provider + provider_user_id) |
| `weight_records` | 사용자별 날짜 체중 이력 |
| `foods` / `user_foods` | 식품 스냅샷 / 내 식품·정기 식품 일정 |
| `medications` / `user_medications` | 약품 스냅샷 / 내 약·정기 복용 설정 |
| `diets` | 날짜별 섭취 식품·복용 약물 JSON 스냅샷 |
| `recent_foods` / `recent_medications` | 사용자별 최근 사용 식품·약 |
| `notifications` / `notification_settings` | 정기 식품·복약 알림 및 알림 시간대 설정 |
| `dashboard_ai_advices` | AI 식단 분석 결과 (입력 해시·일자별 캐시) |
| `posts` / `post_comments` | 커뮤니티 게시글·댓글 |

---

## 🔐 인증 흐름

- **사이트 회원가입**: `POST /api/auth/signup` → 인증 메일 → `/api/auth/verify?token=` → 사용자 생성
- **사이트 로그인**: `POST /api/auth/login` → 응답에 `userId`·`role` 포함 → SecurityContext 세션 저장 + `JSESSIONID` 발급
- **소셜 로그인**: 백엔드 OAuth → `/?login=success&userId=...&provider=...` 리다이렉트 → `localStorage` 저장
- **비밀번호 재설정**: `POST /api/auth/forgot-password` → 재설정 링크 → `/reset-password?token=` → `POST /api/auth/reset-password`
- **보안**: 비밀번호 BCrypt 암호화(평문은 로그인 시 자동 마이그레이션), `anyRequest().authenticated()`, `/api/admin/**`는 ADMIN 권한 필요, 사용자별 API는 세션 `userId`와 요청 `userId` 비교

---

## 📡 API 명세

<details>
<summary><b>인증 / 사용자</b></summary>

| Method | URL | 설명 |
|---|---|---|
| POST | `/api/auth/signup` | 회원가입 |
| POST | `/api/auth/login` | 로그인 |
| POST | `/api/auth/logout` | 로그아웃 |
| GET | `/api/auth/me` | 현재 세션 사용자 조회 |
| POST | `/api/auth/verify-password` | 현재 비밀번호 확인 |
| POST | `/api/auth/change-password` | 비밀번호 변경 |
| GET | `/api/user/me?userId=` | 내 정보 조회 |
| PUT | `/api/user/me` | 내 정보 수정 |
| PUT | `/api/user/me/profile-image` | 프로필 이미지 업로드 |
| DELETE | `/api/user/me/profile-image` | 프로필 이미지 삭제 |
| DELETE | `/api/user/me` | 회원 탈퇴 |
| GET | `/api/users/{userId}/nutrition-goal` | 하루 영양 목표 조회 (직접 설정값 우선, 없으면 KDRIs 자동 계산) |
| PUT | `/api/users/{userId}/nutrition-goal` | 하루 영양 목표 직접 설정 |

</details>

<details>
<summary><b>식품 / 약품</b></summary>

| Method | URL | 설명 |
|---|---|---|
| GET | `/api/foods/search?keyword=&page=&size=` | 식품 검색 |
| GET | `/api/foods/{foodId}` | 식품 상세 |
| GET | `/api/foods/external/{foodCd}` | 식품 코드 상세 |
| GET | `/api/users/{userId}/foods` | 내 식품 목록 |
| POST | `/api/users/{userId}/foods` | 내 식품 등록 (정기 일정 포함 가능) |
| PUT | `/api/users/{userId}/foods/{userFoodId}/schedule` | 정기 식품 일정 수정 |
| DELETE | `/api/users/{userId}/foods/{userFoodId}/schedule` | 정기 식품 일정 해제 |
| DELETE | `/api/users/{userId}/foods/{userFoodId}` | 내 식품 삭제 |
| GET | `/api/medications/search?itemName=&page=&size=` | 약품 검색 |
| GET | `/api/medications/{itemSeq}` | 약품 상세 |
| GET | `/api/users/{userId}/medications` | 내 약 목록 |
| POST | `/api/users/{userId}/medications` | 내 약 등록 |
| PUT | `/api/users/{userId}/medications/{userMedicationId}/schedule` | 정기 복용 설정 수정 |
| DELETE | `/api/users/{userId}/medications/{userMedicationId}/schedule` | 정기 복용 설정 해제 |
| DELETE | `/api/users/{userId}/medications/{userMedicationId}` | 내 약 삭제 |

</details>

<details>
<summary><b>식단 / 복약 / 대시보드 / 챗봇</b></summary>

| Method | URL | 설명 |
|---|---|---|
| GET | `/api/diets/{userId}?date=` | 날짜별 식단 조회 |
| GET/POST/DELETE | `/api/diets/{userId}/recent-foods` | 최근 사용 식품 조회·저장·삭제 |
| GET/POST/DELETE | `/api/diets/{userId}/recent-medications` | 최근 사용 약 조회·저장·삭제 |
| GET | `/api/diets/{userId}/medication-records?date=` | 날짜별 복약 기록 조회 |
| POST | `/api/diets/{userId}/foods` | 식품 추가 (body: date, foodId, time, quantity, memo) |
| PUT | `/api/diets/{userId}/foods/{entryId}` | 식품 기록 수정 |
| DELETE | `/api/diets/{userId}/foods/{entryId}?date=` | 식품 항목 삭제 |
| POST | `/api/diets/{userId}/medications` | 복약 추가 (body: date, itemSeq, time, dosage, memo) |
| PUT | `/api/diets/{userId}/medications/{entryId}` | 복약 기록 수정 |
| PUT | `/api/diets/{userId}/scheduled-medication-status` | 정기 복약 완료 상태 변경 |
| DELETE | `/api/diets/{userId}/medications/{entryId}?date=` | 복약 기록 삭제 |
| POST | `/api/diets/{userId}/medications/sync?date=` | 내 약 목록을 식단에 동기화 |
| POST | `/api/diets/{userId}/foods/sync?date=` | 정기 식품을 식단에 동기화 |
| GET | `/api/users/{userId}/dashboard?date=` | 건강 대시보드 조회 |
| POST | `/api/users/{userId}/dashboard/ai-advice?date=` | AI 식단 조언 수동 생성 (동일 입력은 저장 결과 재사용) |
| POST | `/api/chat` | 개인 기록 기반 챗봇 질의·확인 대화 |

</details>

<details>
<summary><b>커뮤니티</b></summary>

| Method | URL | 설명 |
|---|---|---|
| GET | `/api/posts` | 게시글 목록 |
| GET | `/api/posts/{postId}` | 게시글 상세 |
| POST | `/api/posts` | 게시글 작성 |
| PUT | `/api/posts/{postId}` | 게시글 수정 |
| DELETE | `/api/posts/{postId}?userId=` | 게시글 삭제 |
| GET | `/api/posts/{postId}/comments` | 댓글 목록 |
| POST | `/api/posts/{postId}/comments` | 댓글 작성 |
| DELETE | `/api/posts/{postId}/comments/{commentId}?userId=` | 댓글 삭제 |

</details>

<details>
<summary><b>알림</b></summary>

| Method | URL | 설명 |
|---|---|---|
| GET | `/api/users/{userId}/notifications` | 알림 목록 |
| GET | `/api/users/{userId}/notifications/settings` | 알림 설정 조회 |
| PUT | `/api/users/{userId}/notifications/settings` | 알림 시간대·보관 기간 설정 |
| PUT | `/api/users/{userId}/notifications/{notificationId}/read` | 단일 알림 읽음 처리 |
| PUT | `/api/users/{userId}/notifications/read-all` | 전체 알림 읽음 처리 |
| DELETE | `/api/users/{userId}/notifications/read` | 읽은 알림 삭제 |

</details>

---

## 📚 프로젝트 문서

| 문서 | 내용 |
|---|---|
| [설계 문서](docs/설계문서/) | 요구사항·유스케이스·클래스·ER·WBS·화면 설계 통합본 |
| [DB 설정](DB_SETUP.md) | 데이터베이스 초기 설정 |
| [발표 PDF](docs/ppt/MediMeal_발표자료_수정본.pdf) | 최종 발표자료 PDF |
| [발표 대본](docs/ppt/MediMeal_발표대본.md) | 페이지별 발표 스크립트와 예상 질문 |

---

## 👥 팀 구성

| 이름 | 역할 | 담당 |
|---|---|---|
| 이한호 | 팀장 | 인증, 프로필, 기록, 메인 화면 |
| 김재원 | 팀원 | 식품, 약품, 챗봇, 커뮤니티 |

<div align="center">

---

**MediMeal** · 개인 건강 루틴 관리 플랫폼

</div>
