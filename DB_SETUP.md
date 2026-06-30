# MediMeal — 신규 개발자 DB 설정 가이드

팀 구성: 팀장 이한호(인증·프로필·기록·메인 화면), 팀원 김재원(식품·약품·챗봇·커뮤니티)

## 1. MySQL 계정 생성

MySQL에 root로 접속한 뒤 아래 명령어를 실행하세요.

```sql
CREATE USER 'ssafy'@'localhost' IDENTIFIED BY 'ssafy';
GRANT ALL PRIVILEGES ON medimeal.* TO 'ssafy'@'localhost';
FLUSH PRIVILEGES;
```

> 이미 `ssafy` 계정이 있다면 이 단계는 건너뛰세요.

---

## 2. DB 및 테이블 생성

`backend/src/main/resources/schema.sql` 파일을 실행하세요.

```bash
mysql -u ssafy -p < backend/src/main/resources/schema.sql
```

비밀번호 입력창이 나오면 `ssafy` 를 입력하세요.

또는 MySQL Workbench / DBeaver에서 `schema.sql` 파일을 열고 실행해도 됩니다.

실행 후 생성되는 테이블:

| 테이블 | 설명 |
|--------|------|
| `users` | 사이트 계정 + 소셜 로그인 공통 사용자 |
| `user_profiles` | 사용자 건강 정보, 비밀번호 찾기용 연락 이메일, 하루 영양 목표 직접 설정값(`target_*`) |
| `social_accounts` | 카카오·네이버·구글 연동 정보 |
| `foods` | 식품 영양성분 데이터 |
| `user_foods` | 사용자별 자주 먹는 식품 목록 + 정기 식품 일정(기간·반복·끼니) |
| `medications` | 의약품 개요 데이터 |
| `user_medications` | 사용자별 복용 약물 및 정기 복용 설정 |
| `weight_records` | 사용자별 날짜 체중 이력 |
| `recent_foods` / `recent_medications` | 사용자별 최근 사용 식품·약 |
| `diets` | 사용자별 날짜별 식품/복약 JSON 스냅샷 |
| `notifications` / `notification_settings` | 정기 식품·복약 알림 및 알림 시간대 설정 |
| `dashboard_ai_advices` | 사용자가 직접 생성한 AI 식단 분석과 입력 해시 캐시 |
| `posts` | 커뮤니티 게시글 |
| `post_comments` | 커뮤니티 댓글 |

`schema.sql` 마지막에는 생성된 테이블을 확인하기 위한 `select * from ...` 쿼리가 포함되어 있습니다.

> `users` 테이블에는 관리자 권한용 `role` 컬럼(`USER` 기본 / `ADMIN`)이 포함되어 있습니다. 관리자 계정은 아래처럼 지정합니다.

```sql
UPDATE users SET role = 'ADMIN' WHERE id = 1;   -- 관리자로 만들 계정 id
```

#### 기존 DB 마이그레이션 주의

최신 `schema.sql`에는 `role`, 프로필 이미지, 정기 식품/복약, 알림, 최근 기록, 대시보드 AI 캐시 테이블이 모두 포함되어 있습니다.

기존 데이터가 있는 DB에서 `schema.sql`을 다시 실행하면 테이블이 삭제되므로, 필요한 경우 먼저 백업한 뒤 최신 스키마와 직접 비교해 필요한 컬럼·테이블만 반영하세요.

현재 저장소에 남아 있는 보조 스크립트는 미사용 식품 컬럼 제거용입니다.

```powershell
Get-Content backend\src\main\resources\scripts\drop_unused_food_columns_2.sql |
  & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" --default-character-set=utf8mb4 -u ssafy -p medimeal
```

### 2.1 PowerShell에서 스키마 실행

PowerShell에서 프로젝트 루트로 이동합니다. (경로는 클론한 위치에 맞게 변경하세요.)

```powershell
cd <프로젝트 루트>   # 예: cd C:\workspace\medimeal
```

MySQL CLI가 `PATH`에 잡혀 있으면 아래 명령을 실행합니다.

```powershell
Get-Content backend\src\main\resources\schema.sql |
  mysql --default-character-set=utf8mb4 -u ssafy -p
```

비밀번호는 로컬 설정 기준 `ssafy`입니다.

`mysql` 명령을 찾지 못하면 MySQL 실행 파일 경로를 직접 지정합니다.

```powershell
Get-Content backend\src\main\resources\schema.sql |
  & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" --default-character-set=utf8mb4 -u ssafy -p
```

> `schema.sql`은 전체 초기화용 파일입니다. 실행 시 기존 `medimeal` 테이블을 `DROP TABLE` 후 다시 생성하므로 기존 데이터가 삭제됩니다.

### 2.2 식품/약물 데이터 적재

데이터 적재는 백엔드 실행만으로 자동 수행되지 않습니다.
관리자/개발자가 아래 API를 명시적으로 호출해야 합니다.

먼저 백엔드를 실행합니다.

```powershell
cd backend
.\mvnw spring-boot:run
```

컴파일만 확인하려면 다음을 사용합니다.

```powershell
.\mvnw -DskipTests compile
```

식품 데이터를 적재합니다.

```powershell
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Invoke-RestMethod -Method Post "http://localhost:8080/api/auth/login" `
  -WebSession $session `
  -ContentType "application/json" `
  -Body '{"email":"admin@example.com","password":"password"}'

Invoke-RestMethod -Method Post "http://localhost:8080/api/admin/import/foods?size=200" `
  -WebSession $session
```

약물 데이터를 적재합니다.

```powershell
Invoke-RestMethod -Method Post "http://localhost:8080/api/admin/import/medications?size=200" `
  -WebSession $session
```

`size=100`은 전체 100개만 가져온다는 뜻이 아닙니다.
외부 API를 한 번 호출할 때 100개씩 가져오며, 전체 페이지를 순회합니다.

> 위 로그인 예시는 관리자 계정 이메일·비밀번호로 바꿔 실행하세요. 관리자 권한은 `users.role = 'ADMIN'`이어야 합니다.

### 2.3 적재 상태 확인
MySQL에서 적재 건수를 확인합니다.

```sql
SELECT COUNT(*) FROM medimeal.foods;
SELECT COUNT(*) FROM medimeal.medications;
```

테이블 용량은 다음 SQL로 확인할 수 있습니다.

```sql
SELECT
  table_name,
  table_rows,
  ROUND((data_length + index_length) / 1024 / 1024, 2) AS size_mb
FROM information_schema.tables
WHERE table_schema = 'medimeal'
  AND table_name IN ('foods', 'user_foods', 'medications', 'user_medications', 'diets');
```

### 2.4 검색 API 동작 기준

현재 일반 검색 API는 DB를 기준으로 조회합니다.

```http
GET /api/foods/search?keyword=닭가슴살&page=1&size=20
GET /api/medications/search?itemName=타이레놀&page=1&size=10
```

따라서 import를 하지 않았거나 중간까지만 한 경우, DB에 저장된 범위 안에서만 검색 결과가 나옵니다.

현재 API는 `sort` 파라미터를 받지 않습니다. 식품은 정규화 이름과 검색 우선순위, 약품은 이름 기준으로 정렬합니다.

식품 import는 `upsert` 방식입니다.
중간에 중단해도 이미 저장된 `food_cd`는 중복 삽입되지 않습니다.
다만 재실행 시 현재 구현은 1페이지부터 다시 순회합니다.

### 2.5 데이터 저장 방식

`medications` 테이블에는 e약은요 API의 주요 필드를 저장합니다.

대표 필드:

- `item_seq`
- `entp_name`
- `item_name`
- `efcy_qesitm`
- `use_method_qesitm`
- `atpn_warn_qesitm`
- `atpn_qesitm`
- `intrc_qesitm`
- `se_qesitm`
- `deposit_method_qesitm`
- `item_image`
- `bizrno`
- `open_de`
- `update_de`

`foods` 테이블에는 검색·식단 기록에 실제로 사용하는 핵심 필드만 컬럼으로 저장합니다.

대표 필드:

- `food_cd`
- `food_nm_kr`
- `search_name_normalized` (검색용 정규화 이름)
- `food_cat1_nm`
- `serving_size`
- `serving_weight_g` (1회 제공량 g)
- `energy_kcal`
- `carbohydrate_g`
- `protein_g`
- `fat_g`
- `sugars_g`
- `sodium_mg`
- `is_basic_food` / `search_priority` (검색 정렬 기준)

> 적재만 되고 검색·상세·화면 어디에도 쓰이지 않던 분류·제조사·추가 영양성분 컬럼은 제거했습니다.
> 기존 운영 DB에서 동일하게 제거하려면 아래 마이그레이션을 1회 실행하세요.
>
> ```powershell
> Get-Content backend\src\main\resources\scripts\drop_unused_food_columns_2.sql |
>   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u ssafy -p medimeal
> ```

사용자별 저장 데이터는 다음 테이블에 나뉘어 저장됩니다.

- `user_foods`: 사용자가 저장한 내 식품/자주 먹는 식품 목록, 정기 식품 일정(수량·기간·반복일·끼니)
- `user_medications`: 사용자가 저장한 내 약 목록, 복용량·메모, 정기 복용 일정
- `diets.consumed_foods`: 날짜별 실제 식품 섭취 기록(JSON)
- `diets.current_medications`: 날짜별 실제 복약 기록(JSON)

### 2.6 주의사항

- `/api/admin/import/**` API는 Spring Security의 `hasRole("ADMIN")` 서버측 권한 검사를 받습니다.
- 공공 데이터 import를 실행하려면 먼저 관리자 계정으로 로그인해 세션을 만든 뒤 호출해야 합니다.
- 운영 환경에서는 OAuth·메일·공공 API·GMS 인증값을 환경 변수 또는 배포 비밀값으로 주입하세요.
- 전체 식품 데이터는 양이 많아 적재 시간이 길고 DB 용량이 커질 수 있습니다.

---

## 3. application.properties 확인

`backend/src/main/resources/application.properties`의 DB 접속 정보를 확인하세요.

OAuth·메일·공공 API·GMS 인증값은 Git에 올리지 않는 로컬 전용 파일로 관리합니다. 아래 예시 파일을 복사해 실제 값을 채우면 백엔드 실행 시 자동으로 읽힙니다.

```powershell
Copy-Item backend\src\main\resources\application-local.properties.example `
  backend\src\main\resources\application-local.properties
```

`application-local.properties`는 `.gitignore`에 포함되어 있으므로 커밋하지 않습니다. 환경 변수로 주입해도 동일하게 동작합니다.

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/medimeal?useSSL=false&serverTimezone=Asia/Seoul&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true
spring.datasource.username=${DB_USERNAME:ssafy}
spring.datasource.password=${DB_PASSWORD:ssafy}
```

로컬 MySQL 포트가 3306이 아니라면 URL의 포트 번호를 수정하세요.

---

## 4. 소셜 로그인·GMS 키 설정

소셜 로그인을 사용하려면 각 플랫폼 개발자 콘솔에서 앱을 등록하고  
아래 환경 변수를 실행 터미널 또는 IDE Run Configuration에 설정해야 합니다. 실제 값을 `application.properties`에 커밋하지 마세요.

### 카카오
- 콘솔: https://developers.kakao.com
- 앱 등록 후 **REST API 키**를 복사

```powershell
$env:KAKAO_CLIENT_ID = '<발급받은 REST API 키>'
$env:KAKAO_CLIENT_SECRET = '<선택 Client Secret>'
```

카카오 콘솔 → 앱 설정 → 카카오 로그인 → Redirect URI에 아래 주소 등록:
```
http://localhost:8080/login/oauth2/code/kakao
```

---

### 네이버
- 콘솔: https://developers.naver.com
- 앱 등록 후 **Client ID / Client Secret** 복사

```powershell
$env:NAVER_CLIENT_ID = '<발급받은 Client ID>'
$env:NAVER_CLIENT_SECRET = '<발급받은 Client Secret>'
```

네이버 콘솔 → 애플리케이션 → API 설정 → Callback URL에 등록:
```
http://localhost:8080/login/oauth2/code/naver
```

---

### 구글
- 콘솔: https://console.cloud.google.com
- OAuth 2.0 클라이언트 ID 생성 후 **Client ID / Client Secret** 복사

```powershell
$env:GOOGLE_CLIENT_ID = '<발급받은 Client ID>'
$env:GOOGLE_CLIENT_SECRET = '<발급받은 Client Secret>'
```

구글 콘솔 → 사용자 인증 정보 → 승인된 리디렉션 URI에 등록:
```
http://localhost:8080/login/oauth2/code/google
```

---

### SSAFY GMS / AI

챗봇과 대시보드 AI 식단 분석은 Spring AI의 OpenAI 호환 설정으로 GMS를 호출합니다.

```powershell
$env:GMS_KEY = '<발급받은 GMS API 키>'
$env:OPENAI_CHAT_MODEL = 'gpt-5-nano'
$env:OPENAI_REASONING_EFFORT = 'minimal'
```

현재 서비스의 AI 기능은 의도 분류, 짧은 응답, JSON 구조화, 최근 7일 식단 요약이 중심이므로 경량 GPT-5 계열 모델과 minimal reasoning 설정을 사용합니다.

---

## 5. 실행 순서

```bash
# 1. 백엔드 실행 (포트 8080)
cd backend
./mvnw spring-boot:run

# 2. 프론트엔드 실행 (포트 5173)
cd frontend
npm install
npm run dev
```

브라우저에서 http://localhost:5173 으로 접속하면 됩니다.

---

## 6. 정상 동작 확인

백엔드 서버 실행 후 콘솔 로그에서 DB 연결 오류 여부를 확인하세요.

로그에 아래와 같은 메시지가 없으면 정상입니다:
```
Communications link failure
Access denied for user
Table 'medimeal.users' doesn't exist
```
