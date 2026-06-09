# MediMeal — 신규 개발자 DB 설정 가이드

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
| `user_profiles` | 사용자 건강 정보와 비밀번호 찾기용 연락 이메일 |
| `social_accounts` | 카카오·네이버·구글 연동 정보 |
| `foods` | 식품 영양성분 데이터 |
| `medications` | 의약품 개요 데이터 |
| `user_medications` | 사용자별 복용 약물 |
| `diets` | 사용자별 날짜별 식단 JSON 스냅샷 |
| `posts` | 커뮤니티 게시글 |
| `post_comments` | 커뮤니티 댓글 |

`schema.sql` 마지막에는 생성된 테이블을 확인하기 위한 `select * from ...` 쿼리가 포함되어 있습니다.

> `users` 테이블에는 관리자 권한용 `role` 컬럼(`USER` 기본 / `ADMIN`)이 포함되어 있습니다. 관리자 지정 방법은 [docs/ADMIN_ROLE.md](docs/ADMIN_ROLE.md)를 참고하세요.

#### 기존 DB에 role 컬럼 추가 (이미 운영 중인 경우)

`role` 컬럼이 없는 기존 DB는 새로 `schema.sql`을 돌리지 않고 아래 마이그레이션만 1회 실행하면 됩니다.

```sql
ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' AFTER name;
UPDATE users SET role = 'ADMIN' WHERE id = 1;   -- 관리자로 만들 계정 id
```

### 2.1 PowerShell에서 스키마 실행

PowerShell에서 프로젝트 루트로 이동합니다.

```powershell
cd "C:\Users\jk007\OneDrive\바탕 화면\원본\medimeal_final_gwangju_02_kl-master"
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
Invoke-RestMethod -Method Post "http://localhost:8080/api/admin/import/foods?size=100"
```

약물 데이터를 적재합니다.

```powershell
Invoke-RestMethod -Method Post "http://localhost:8080/api/admin/import/medications?size=100"
```

`size=100`은 전체 100개만 가져온다는 뜻이 아닙니다.
외부 API를 한 번 호출할 때 100개씩 가져오며, 전체 페이지를 순회합니다.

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
  AND table_name IN ('foods', 'medications', 'user_medications', 'diets');
```

### 2.4 검색 API 동작 기준

현재 일반 검색 API는 DB를 기준으로 조회합니다.

```http
GET /api/foods/search?keyword=닭가슴살&page=1&size=20
GET /api/medications/search?itemName=타이레놀&page=1&size=10
```

따라서 import를 하지 않았거나 중간까지만 한 경우, DB에 저장된 범위 안에서만 검색 결과가 나옵니다.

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
- `open_de`
- `update_de`

`foods` 테이블에는 자주 쓰는 핵심 필드를 컬럼으로 저장합니다.

대표 필드:

- `food_cd`
- `food_nm_kr`
- `food_cat1_nm`
- `food_cat2_nm`
- `food_cat3_nm`
- `serving_size`
- `item_report_no`
- `maker_nm`
- `research_ymd`
- `update_date`
- `energy_kcal`
- `carbohydrate_g`
- `protein_g`
- `fat_g`
- `sugars_g`
- `sodium_mg`
- `raw_payload`

주의: 현재 `raw_payload`는 API 원본 전체 필드가 아니라, 서버 DTO에 매핑된 필드 중심으로 저장됩니다.
외부 API 원본 전체 컬럼 보존이 필요하면 `raw_payload` 저장 방식을 별도로 보강해야 합니다.

### 2.6 주의사항

- 현재 `/api/admin/import/**` API는 실제 관리자 권한 검사를 하지 않습니다.
- URL을 알고 있으면 호출할 수 있으므로 외부에 노출된 환경에서는 사용하면 안 됩니다.
- 운영 전에는 관리자 권한, 토큰, 또는 내부망 제한이 필요합니다.
- 전체 식품 데이터는 양이 많아 적재 시간이 길고 DB 용량이 커질 수 있습니다.

---

## 3. application.properties 확인

`backend/src/main/resources/application.properties` 의 DB 접속 정보를 확인하세요.

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/medimeal?useSSL=false&serverTimezone=Asia/Seoul&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true
spring.datasource.username=ssafy
spring.datasource.password=ssafy
```

로컬 MySQL 포트가 3306이 아니라면 URL의 포트 번호를 수정하세요.

---

## 4. 소셜 로그인 키 설정

소셜 로그인을 사용하려면 각 플랫폼 개발자 콘솔에서 앱을 등록하고  
아래 항목을 `application.properties`에 입력해야 합니다.

### 카카오
- 콘솔: https://developers.kakao.com
- 앱 등록 후 **REST API 키**를 복사

```properties
kakao.client-id=발급받은_REST_API_키
kakao.client-secret=                          # 보안 강화 시 입력 (선택)
kakao.redirect-uri=http://localhost:8080/login/oauth2/code/kakao
```

카카오 콘솔 → 앱 설정 → 카카오 로그인 → Redirect URI에 아래 주소 등록:
```
http://localhost:8080/login/oauth2/code/kakao
```

---

### 네이버
- 콘솔: https://developers.naver.com
- 앱 등록 후 **Client ID / Client Secret** 복사

```properties
naver.client-id=발급받은_Client_ID
naver.client-secret=발급받은_Client_Secret
naver.redirect-uri=http://localhost:8080/login/oauth2/code/naver
```

네이버 콘솔 → 애플리케이션 → API 설정 → Callback URL에 등록:
```
http://localhost:8080/login/oauth2/code/naver
```

---

### 구글
- 콘솔: https://console.cloud.google.com
- OAuth 2.0 클라이언트 ID 생성 후 **Client ID / Client Secret** 복사

```properties
google.client-id=발급받은_Client_ID
google.client-secret=발급받은_Client_Secret
google.redirect-uri=http://localhost:8080/login/oauth2/code/google
```

구글 콘솔 → 사용자 인증 정보 → 승인된 리디렉션 URI에 등록:
```
http://localhost:8080/login/oauth2/code/google
```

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
