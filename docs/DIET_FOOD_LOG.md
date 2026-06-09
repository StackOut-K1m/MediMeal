# 식단 — 음식 등록 기능

날짜별로 "오늘 무엇을 먹었는지"를 **끼니(아침/점심/저녁/간식)별 + 수량**과 함께 기록하는 기능입니다.
약물 기록은 이 기능 범위에 포함하지 않습니다(기존 약물 기록과 분리).

## 개요

- 사용자가 음식을 검색해 끼니·수량을 정해 등록한다.
- 등록된 음식은 끼니별로 묶여 표시되고, 하루 영양 합계(칼로리·탄수화물·단백질·지방)가 계산된다.
- 항목 단위로 삭제할 수 있다.

## 데이터 저장 방식

별도 테이블을 추가하지 않고 **기존 `diets` 테이블의 `consumed_foods` JSON 컬럼**을 그대로 사용한다.
(스키마·매퍼 SQL 변경 없음. 팀원이 만든 `diets` 구조 유지)

- `diets` : 사용자 × 날짜 1행 (`uq_diets_user_date`)
- `consumed_foods` : 음식 항목들의 JSON 배열
- 배열 원소 = `DietJsonEntry { time, source, data }`
  - `time` : 끼니 구분 (`BREAKFAST` / `LUNCH` / `DINNER` / `SNACK`)
  - `source` : `"food"` 고정
  - `data` : 음식 스냅샷 + `entryId`(삭제용 UUID) + `quantity`(수량)

저장되는 JSON 예시:

```json
[
  {
    "time": "BREAKFAST",
    "source": "food",
    "data": {
      "foodId": 50258,
      "name": "현미밥",
      "category": "밥류",
      "servingUnit": "100g",
      "nutrients": { "calories": 148.0, "carbohydrate": 35.0, "protein": 2.0, "fat": 0.0, "sodium": 115.0, "sugars": 11.0 },
      "entryId": "f2601778-0da2-4465-8c3d-69be2781afdb",
      "quantity": 2.0
    }
  }
]
```

> 음식의 영양값은 **공공 데이터 기준 1회 제공량 값**을 그대로 박제한다(섭취 시점 스냅샷).
> 합계는 `영양값 × quantity`로 계산하며, 합계 자체는 DB에 저장하지 않는다.

## 백엔드 구성

| 파일 | 역할 |
|---|---|
| `domain/diet/dto/AddDietFoodRequest.java` | 음식 추가 요청 DTO — `date`, `foodId`, `time`(끼니), `quantity` |
| `domain/diet/client/FoodServiceDietClient.java` | `FoodService.getDetail(foodId)`로 실제 음식 영양 정보 조회 |
| `domain/diet/service/DietService.java` | `addFood`(끼니·수량·entryId 부여), `deleteFood`(entryId로 제거) |
| `domain/diet/controller/DietController.java` | 음식 추가/삭제 엔드포인트 |
| `global/exception/GlobalExceptionHandler.java` | 검증 실패(`IllegalArgumentException`)를 HTTP 400으로 응답 |

- `DietMapper.xml`은 변경하지 않음 — 음식 추가/삭제 모두 기존 `updateFoods`(배열 전체 갱신)를 재사용한다.
- `DietJsonEntry` record도 변경하지 않음 — 수량은 `data` 맵 안에 `quantity`로 넣어 회피한다.

## API

| Method | URL | 설명 |
|---|---|---|
| GET | `/api/diets/{userId}?date=YYYY-MM-DD` | 날짜별 식단 조회(없으면 빈 행 생성) |
| POST | `/api/diets/{userId}/foods` | 음식 추가 |
| DELETE | `/api/diets/{userId}/foods/{entryId}?date=YYYY-MM-DD` | 음식 항목 삭제 |

### 음식 추가 요청 본문

```json
{ "date": "2026-06-09", "foodId": 50258, "time": "BREAKFAST", "quantity": 2 }
```

### 검증 규칙

- `time`(끼니)은 `BREAKFAST` / `LUNCH` / `DINNER` / `SNACK` 중 하나여야 한다. 아니면 **400**.
- `foodId`는 양수여야 한다. 없으면 **400**.
- `quantity`가 없거나 0 이하면 **기본 1**로 처리한다.

## 프론트엔드 구성

| 파일 | 역할 |
|---|---|
| `api/dietApi.js` | `searchFoods` / `getDiet` / `addDietFood` / `deleteDietFood` |
| `views/DietView.vue` | 날짜 선택, 음식 검색·추가(끼니·수량), 끼니별 목록·삭제, 하루 영양 합계 |
| `router/index.js` | `/diet` 라우트(로그인 가드) |
| `components/common/AppHeader.vue` | 헤더 "식단" 메뉴 |

### 화면 흐름

1. 헤더 **식단** → `/diet` (비로그인 시 `/login`)
2. 날짜 선택 → 해당 날짜 식단 조회
3. 음식 검색 → 끼니·수량 선택 → **추가**
4. **하루 영양 합계** 카드 + 끼니별 섹션 표시
5. 항목 **삭제**

## 주의사항 / 한계

- 검색 결과가 비어 있으면 `foods` 테이블이 비어 있는 것이다. `POST /api/admin/import/foods`로 공공 데이터를 먼저 적재해야 한다([DB_SETUP.md](../DB_SETUP.md) 참고).
- 영양 합계는 프론트(또는 표시단)에서 계산하며, `DietResponse`(공유 응답 DTO)는 변경하지 않았다.
- 약물 기록(`diets.current_medications`)은 이 기능에서 건드리지 않는다.
- `DietController` / `DietService`는 약물 기능과 공유하는 파일이므로, **음식 관련 메서드만** 추가/수정했다(머지 충돌 최소화).
