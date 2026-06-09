# Data Import Guide

이 문서는 식품/약물/식단 기능을 위한 DB 테이블 생성과 공공데이터 적재 방법을 정리합니다.

## 1. 대상 테이블

추가 생성 대상은 다음 테이블입니다.

- `foods`: 식품 영양성분 데이터
- `medications`: 의약품 개요 데이터
- `user_medications`: 사용자별 복용 약물
- `diets`: 사용자별 날짜별 식단 JSON 스냅샷

테이블 생성 SQL은 아래 파일에 있습니다.

```text
backend/src/main/resources/scripts/create_food_medication_diet_tables.sql
```

이 SQL은 `DROP TABLE`을 포함하지 않고, `CREATE TABLE IF NOT EXISTS`만 사용합니다.

## 2. 스키마 생성

PowerShell에서 프로젝트 루트로 이동합니다.

```powershell
cd C:\Users\user\Desktop\workspace\medimeal_final_gwangju_02_kl
```

MySQL CLI가 `PATH`에 잡혀 있으면 아래 명령을 실행합니다.

```powershell
Get-Content backend\src\main\resources\scripts\create_food_medication_diet_tables.sql |
  mysql --default-character-set=utf8mb4 -u ssafy -p medimeal
```

비밀번호는 로컬 설정 기준 `ssafy`입니다.

`mysql` 명령을 찾지 못하면 MySQL 실행 파일 경로를 직접 지정합니다.

```powershell
Get-Content backend\src\main\resources\scripts\create_food_medication_diet_tables.sql |
  & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" --default-character-set=utf8mb4 -u ssafy -p medimeal
```

## 3. 백엔드 실행

```powershell
cd C:\Users\user\Desktop\workspace\medimeal_final_gwangju_02_kl\backend
.\mvnw spring-boot:run
```

컴파일만 확인하려면 다음을 사용합니다.

```powershell
.\mvnw -DskipTests compile
```

## 4. 데이터 적재 API

데이터 적재는 백엔드 실행만으로 자동 수행되지 않습니다.
관리자/개발자가 아래 API를 명시적으로 호출해야 합니다.

### 식품 데이터 적재

```powershell
Invoke-RestMethod -Method Post "http://localhost:8080/api/admin/import/foods?size=100"
```

### 약물 데이터 적재

```powershell
Invoke-RestMethod -Method Post "http://localhost:8080/api/admin/import/medications?size=100"
```

`size=100`은 전체 100개만 가져온다는 뜻이 아닙니다.
외부 API를 한 번 호출할 때 100개씩 가져오며, 전체 페이지를 순회합니다.

## 5. 진행 상태 확인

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

## 6. 현재 적재 상태 참고

현재 작업 기준으로:

- 약물 데이터는 전체 적재를 완료했습니다.
- 식품 데이터는 전체량이 많아 중간에 적재를 중단했습니다.

식품 import는 `upsert` 방식입니다.
중간에 중단해도 이미 저장된 `food_cd`는 중복 삽입되지 않습니다.
다만 재실행 시 현재 구현은 1페이지부터 다시 순회합니다.

## 7. 검색 API 동작 기준

현재 일반 검색 API는 DB를 기준으로 조회합니다.

```http
GET /api/foods/search?keyword=닭가슴살&page=1&size=20
GET /api/medications/search?itemName=타이레놀&page=1&size=10
```

따라서 import를 하지 않았거나 중간까지만 한 경우, DB에 저장된 범위 안에서만 검색 결과가 나옵니다.

## 8. 데이터 저장 방식

### 약물

`medications` 테이블에 e약은요 API의 주요 필드를 저장합니다.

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

### 식품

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

## 9. 주의사항

- 현재 `/api/admin/import/**` API는 실제 관리자 권한 검사를 하지 않습니다.
- URL을 알고 있으면 호출할 수 있으므로 외부에 노출된 환경에서는 사용하면 안 됩니다.
- 운영 전에는 관리자 권한, 토큰, 또는 내부망 제한이 필요합니다.
- 전체 식품 데이터는 양이 많아 적재 시간이 길고 DB 용량이 커질 수 있습니다.
