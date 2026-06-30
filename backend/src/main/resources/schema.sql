-- ============================================================
--  MediMeal DB 초기 스키마
--  대상 DB : medimeal
--  문자셋  : utf8mb4 / utf8mb4_unicode_ci
-- ============================================================

CREATE DATABASE IF NOT EXISTS medimeal
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE medimeal;

DROP TABLE IF EXISTS recent_medications;
DROP TABLE IF EXISTS recent_foods;
DROP TABLE IF EXISTS notification_settings;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS dashboard_ai_advices;
DROP TABLE IF EXISTS post_comments;
DROP TABLE IF EXISTS posts;
DROP TABLE IF EXISTS diets;
DROP TABLE IF EXISTS weight_records;
DROP TABLE IF EXISTS user_medications;
DROP TABLE IF EXISTS medications;
DROP TABLE IF EXISTS user_foods;
DROP TABLE IF EXISTS foods;
DROP TABLE IF EXISTS social_accounts;
DROP TABLE IF EXISTS user_profiles;
DROP TABLE IF EXISTS users;

-- ------------------------------------------------------------
-- 1. users  (사이트 계정 + 소셜 공통 사용자 테이블)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  email             VARCHAR(255)          DEFAULT NULL,        -- 소셜은 null 가능
  password          VARCHAR(255)          DEFAULT NULL,        -- 소셜은 null
  name              VARCHAR(100) NOT NULL,
  role              VARCHAR(20)  NOT NULL DEFAULT 'USER',        -- USER | ADMIN
  profile_image_url VARCHAR(500)          DEFAULT NULL,
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 2. user_profiles  (선택적 프로필 정보 — users와 1:1)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_profiles (
  id             BIGINT        NOT NULL,                        -- users.id 와 동일 (PK + FK)
  nickname       VARCHAR(50)            DEFAULT NULL,
  phone          VARCHAR(20)            DEFAULT NULL,
  birth_date     DATE                   DEFAULT NULL,
  gender         VARCHAR(10)            DEFAULT NULL,           -- MALE | FEMALE | OTHER
  height         DECIMAL(5,2)           DEFAULT NULL,           -- cm
  weight         DECIMAL(5,2)           DEFAULT NULL,           -- kg
  target_weight  DECIMAL(5,2)           DEFAULT NULL,           -- 목표 체중(kg)
  activity_level VARCHAR(20)            DEFAULT NULL,           -- LOW | NORMAL | HIGH | VERY_HIGH
  health_goal    VARCHAR(20)            DEFAULT NULL,           -- DIET | MAINTAIN | MUSCLE
  allergy        TEXT                   DEFAULT NULL,
  contact_email  VARCHAR(255)           DEFAULT NULL,           -- 비밀번호 찾기·알림용 이메일
  target_calories     DECIMAL(7,2)      DEFAULT NULL,           -- 영양 목표(직접 설정 시). NULL이면 자동 계산값 사용
  target_carbohydrate DECIMAL(7,2)      DEFAULT NULL,
  target_protein      DECIMAL(7,2)      DEFAULT NULL,
  target_fat          DECIMAL(7,2)      DEFAULT NULL,
  target_sodium       DECIMAL(8,2)      DEFAULT NULL,
  updated_at     DATETIME               DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_profile_user FOREIGN KEY (id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 2-1. weight_records  (사용자별 일자 체중 이력)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS weight_records (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  user_id        BIGINT        NOT NULL,
  record_date    DATE          NOT NULL,
  weight         DECIMAL(5,2)  NOT NULL,
  created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_weight_records_user_date (user_id, record_date),
  KEY idx_weight_records_user_date (user_id, record_date),
  CONSTRAINT fk_weight_records_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 3. social_accounts  (카카오·네이버·구글 연동 정보)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS social_accounts (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  user_id          BIGINT       NOT NULL,
  provider         VARCHAR(20)  NOT NULL,                     -- 'KAKAO' | 'NAVER' | 'GOOGLE'
  provider_user_id VARCHAR(255) NOT NULL,
  email            VARCHAR(255)          DEFAULT NULL,
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_social (provider, provider_user_id),
  CONSTRAINT fk_social_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 4. medications  (e약은요 API 응답 스냅샷)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS medications (
  id                     BIGINT       NOT NULL AUTO_INCREMENT,
  item_seq               VARCHAR(50)  NOT NULL,
  entp_name              VARCHAR(255)          DEFAULT NULL,
  item_name              VARCHAR(500) NOT NULL,
  efcy_qesitm            TEXT                  DEFAULT NULL,
  use_method_qesitm      TEXT                  DEFAULT NULL,
  atpn_warn_qesitm       TEXT                  DEFAULT NULL,
  atpn_qesitm            TEXT                  DEFAULT NULL,
  intrc_qesitm           TEXT                  DEFAULT NULL,
  se_qesitm              TEXT                  DEFAULT NULL,
  deposit_method_qesitm  TEXT                  DEFAULT NULL,
  item_image             VARCHAR(500)          DEFAULT NULL,
  bizrno                 VARCHAR(20)           DEFAULT NULL,        -- 업체 사업자등록번호
  open_de                VARCHAR(20)           DEFAULT NULL,
  update_de              VARCHAR(20)           DEFAULT NULL,
  source                 VARCHAR(30)  NOT NULL DEFAULT 'DRB_EASY_DRUG_INFO',
  created_at             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_medications_item_seq (item_seq),
  UNIQUE KEY uq_medications_item_name (item_name)   -- 중복 이름 적재 차단 (INSERT IGNORE로 첫 건만 저장)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 5. user_medications  (사용자별 복용 약물)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_medications (
  id             BIGINT   NOT NULL AUTO_INCREMENT,
  user_id        BIGINT   NOT NULL,
  medication_id  BIGINT   NOT NULL,
  dosage         VARCHAR(100)      DEFAULT NULL,                -- 복용량 (예: 1정, 500mg)
  dose_time      VARCHAR(100)      DEFAULT NULL,                -- 복용 시간 (예: 아침,점심,저녁)
  memo           VARCHAR(500)      DEFAULT NULL,                -- 메모
  start_date     DATE              DEFAULT NULL,
  end_date       DATE              DEFAULT NULL,
  interval_days  INT               DEFAULT NULL,
  dose_times     JSON              DEFAULT NULL,
  is_favorite    TINYINT(1) NOT NULL DEFAULT 0,               -- 사용자가 직접 지정한 즐겨찾기
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_user_medication (user_id, medication_id),
  KEY idx_user_medications_schedule (user_id, start_date, end_date, interval_days),
  CONSTRAINT fk_user_medications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_medications_medication FOREIGN KEY (medication_id) REFERENCES medications (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 6. foods  (식품 영양성분 API 응답 스냅샷)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS foods (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  food_cd         VARCHAR(50)  NOT NULL,
  food_nm_kr      VARCHAR(500) NOT NULL,
  search_name_normalized VARCHAR(500)   DEFAULT NULL,        -- 검색용 정규화 이름(소문자·태그/용량/수식어 제거)
  food_cat1_nm    VARCHAR(255)          DEFAULT NULL,
  serving_size    VARCHAR(100)          DEFAULT NULL,
  energy_kcal     DOUBLE                DEFAULT NULL,
  carbohydrate_g  DOUBLE                DEFAULT NULL,
  protein_g       DOUBLE                DEFAULT NULL,
  fat_g           DOUBLE                DEFAULT NULL,
  sugars_g        DOUBLE                DEFAULT NULL,
  sodium_mg       DOUBLE                DEFAULT NULL,
  is_basic_food   TINYINT(1)   NOT NULL DEFAULT 0,           -- 원물/기초 식재료 여부(검색 우선)
  search_priority INT          NOT NULL DEFAULT 100,         -- 검색 정렬 우선순위(낮을수록 상단)
  serving_weight_g DOUBLE               DEFAULT NULL,        -- 1회 제공량(g): Z10500(총 중량) 우선 → 카테고리 기본값 → 100
  source          VARCHAR(30)  NOT NULL DEFAULT 'FOOD_NTR_CPNT_DB',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_foods_food_cd (food_cd),
  UNIQUE KEY uq_foods_food_nm_kr (food_nm_kr),   -- 중복 이름 적재 차단 (INSERT IGNORE로 첫 건만 저장)
  KEY idx_foods_search_name_normalized (search_name_normalized),
  KEY idx_foods_basic_priority (is_basic_food, search_priority),
  FULLTEXT KEY ftx_foods_name (food_nm_kr) WITH PARSER ngram   -- 부분일치 검색 가속(MATCH AGAINST), 한글 ngram 토크나이저
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 6-1. user_foods  (사용자별 내 식품 목록)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_foods (
  id            BIGINT   NOT NULL AUTO_INCREMENT,
  user_id       BIGINT   NOT NULL,
  food_id       BIGINT   NOT NULL,
  memo          VARCHAR(500)      DEFAULT NULL,                -- 메모
  quantity      VARCHAR(100)      DEFAULT NULL,                -- 정기 등록 수량 (예: 1인분)
  amount        DOUBLE            DEFAULT NULL,                -- 사용자가 입력한 섭취량
  amount_unit   VARCHAR(10)       DEFAULT NULL,                -- COUNT(개) 또는 GRAM(g)
  start_date    DATE              DEFAULT NULL,
  end_date      DATE              DEFAULT NULL,
  interval_days INT               DEFAULT NULL,
  meal_times    JSON              DEFAULT NULL,                -- 끼니 (BREAKFAST,LUNCH,DINNER,SNACK)
  is_favorite   TINYINT(1) NOT NULL DEFAULT 0,                 -- 사용자가 직접 지정한 즐겨찾기
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_user_food (user_id, food_id),
  KEY idx_user_foods_schedule (user_id, start_date, end_date, interval_days),
  CONSTRAINT fk_user_foods_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_foods_food FOREIGN KEY (food_id) REFERENCES foods (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 6-2. notifications  (정기 식품·복약 사이트 내 알림)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  user_id        BIGINT       NOT NULL,
  type           VARCHAR(20)  NOT NULL,                       -- FOOD | MEDICATION | NOTICE | INQUIRY
  source_id      BIGINT       NOT NULL,                       -- user_foods.id | user_medications.id
  schedule_date  DATE         NOT NULL,
  schedule_slot  VARCHAR(20)  NOT NULL,                       -- BREAKFAST | MORNING | ...
  title          VARCHAR(100) NOT NULL,
  message        VARCHAR(500) NOT NULL,
  target_url     VARCHAR(100) NOT NULL,
  is_read        TINYINT(1)   NOT NULL DEFAULT 0,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  read_at        DATETIME              DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_notifications_schedule (user_id, type, source_id, schedule_date, schedule_slot),
  KEY idx_notifications_user_read_created (user_id, is_read, created_at),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notification_settings (
  user_id        BIGINT      NOT NULL,
  morning_time   TIME        NOT NULL DEFAULT '08:00:00',
  lunch_time     TIME        NOT NULL DEFAULT '12:00:00',
  snack_time     TIME        NOT NULL DEFAULT '15:00:00',
  dinner_time    TIME        NOT NULL DEFAULT '18:00:00',
  bedtime_time   TIME        NOT NULL DEFAULT '22:00:00',
  retention_days INT         NOT NULL DEFAULT 30,
  updated_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  CONSTRAINT fk_notification_settings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 7. posts  (건강 커뮤니티 게시글)
--   category: DIET | QUESTION | REVIEW | INFO | CHAT | FEEDBACK
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS posts (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL,
  category    VARCHAR(20)  NOT NULL DEFAULT 'CHAT',
  title       VARCHAR(200) NOT NULL,
  content     TEXT         NOT NULL,
  view_count  INT          NOT NULL DEFAULT 0,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_posts_category (category),
  INDEX idx_posts_created_at (created_at),
  CONSTRAINT fk_posts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 8. post_comments  (게시글 댓글)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS post_comments (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  post_id     BIGINT        NOT NULL,
  user_id     BIGINT        NOT NULL,
  content     VARCHAR(1000) NOT NULL,
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_comments_post_id (post_id),
  CONSTRAINT fk_comments_post FOREIGN KEY (post_id) REFERENCES posts (id) ON DELETE CASCADE,
  CONSTRAINT fk_comments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 9. diets  (사용자별 날짜별 식단 JSON 스냅샷)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS diets (
  id                   BIGINT   NOT NULL AUTO_INCREMENT,
  user_id              BIGINT   NOT NULL,
  diet_date            DATE     NOT NULL,
  consumed_foods       JSON     NOT NULL,
  current_medications  JSON     NOT NULL,
  created_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_diets_user_date (user_id, diet_date),
  CONSTRAINT fk_diets_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 10. dashboard_ai_advices  (사용자가 요청해 생성한 AI 식단 분석 캐시)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dashboard_ai_advices (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  user_id        BIGINT       NOT NULL,
  advice_date    DATE         NOT NULL,
  input_hash     CHAR(64)     NOT NULL,
  prompt_version VARCHAR(30)  NOT NULL,
  model_name     VARCHAR(100)          DEFAULT NULL,
  advice_json    JSON         NOT NULL,
  generated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_dashboard_ai_advices_user_date (user_id, advice_date),
  CONSTRAINT fk_dashboard_ai_advices_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 11. recent_foods  (사용자별 최근 사용 식품 — DB 저장, X 시 영구 삭제)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS recent_foods (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  user_id      BIGINT      NOT NULL,
  food_id      BIGINT      NOT NULL,
  amount       DOUBLE               DEFAULT NULL,        -- 마지막 사용 섭취량
  amount_unit  VARCHAR(10)          DEFAULT NULL,        -- COUNT | GRAM
  last_used_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  -- 수량/단위가 다르면 별도 항목으로 누적(같은 수량 재추가는 시각만 갱신)
  UNIQUE KEY uq_recent_foods (user_id, food_id, amount, amount_unit),
  KEY idx_recent_foods_food (food_id),
  CONSTRAINT fk_recent_foods_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_recent_foods_food FOREIGN KEY (food_id) REFERENCES foods (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 12. recent_medications  (사용자별 최근 사용 약 — DB 저장, X 시 영구 삭제)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS recent_medications (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  user_id       BIGINT      NOT NULL,
  medication_id BIGINT      NOT NULL,
  dosage        VARCHAR(100) NOT NULL DEFAULT '',        -- 복용량(용량이 다르면 별도 항목)
  last_used_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_recent_medications (user_id, medication_id, dosage),
  KEY idx_recent_meds_med (medication_id),
  CONSTRAINT fk_recent_meds_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_recent_meds_med FOREIGN KEY (medication_id) REFERENCES medications (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

select *
from users;

select *
from social_accounts;

select *
from user_profiles;

select *
from weight_records;

select *
from dashboard_ai_advices;

select *
from medications;

select *
from user_medications;

select *
from foods;

select *
from posts;

select *
from post_comments;

select *
from diets;

-- UPDATE users SET role = 'ADMIN' WHERE id = 1;
