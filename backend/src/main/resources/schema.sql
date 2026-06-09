-- ============================================================
--  MediMeal DB 초기 스키마
--  대상 DB : medimeal
--  문자셋  : utf8mb4 / utf8mb4_unicode_ci
-- ============================================================

CREATE DATABASE IF NOT EXISTS medimeal
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE medimeal;

DROP TABLE IF EXISTS post_comments;
DROP TABLE IF EXISTS posts;
DROP TABLE IF EXISTS diets;
DROP TABLE IF EXISTS user_medications;
DROP TABLE IF EXISTS medications;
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
  activity_level VARCHAR(20)            DEFAULT NULL,           -- LOW | NORMAL | HIGH | VERY_HIGH
  health_goal    VARCHAR(20)            DEFAULT NULL,           -- DIET | MAINTAIN | MUSCLE
  allergy        TEXT                   DEFAULT NULL,
  contact_email  VARCHAR(255)           DEFAULT NULL,           -- 비밀번호 찾기·알림용 이메일
  updated_at     DATETIME               DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_profile_user FOREIGN KEY (id) REFERENCES users (id) ON DELETE CASCADE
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
  open_de                VARCHAR(20)           DEFAULT NULL,
  update_de              VARCHAR(20)           DEFAULT NULL,
  source                 VARCHAR(30)  NOT NULL DEFAULT 'DRB_EASY_DRUG_INFO',
  created_at             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_medications_item_seq (item_seq),
  INDEX idx_medications_item_name (item_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- 5. user_medications  (사용자별 복용 약물)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_medications (
  id             BIGINT   NOT NULL AUTO_INCREMENT,
  user_id        BIGINT   NOT NULL,
  medication_id  BIGINT   NOT NULL,
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_user_medication (user_id, medication_id),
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
  food_cat1_nm    VARCHAR(255)          DEFAULT NULL,
  food_cat2_nm    VARCHAR(255)          DEFAULT NULL,
  food_cat3_nm    VARCHAR(255)          DEFAULT NULL,
  serving_size    VARCHAR(100)          DEFAULT NULL,
  item_report_no  VARCHAR(100)          DEFAULT NULL,
  maker_nm        VARCHAR(255)          DEFAULT NULL,
  research_ymd    VARCHAR(20)           DEFAULT NULL,
  update_date     VARCHAR(20)           DEFAULT NULL,
  energy_kcal     DOUBLE                DEFAULT NULL,
  carbohydrate_g  DOUBLE                DEFAULT NULL,
  protein_g       DOUBLE                DEFAULT NULL,
  fat_g           DOUBLE                DEFAULT NULL,
  sugars_g        DOUBLE                DEFAULT NULL,
  sodium_mg       DOUBLE                DEFAULT NULL,
  raw_payload     JSON                  DEFAULT NULL,
  source          VARCHAR(30)  NOT NULL DEFAULT 'FOOD_NTR_CPNT_DB',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_foods_food_cd (food_cd),
  INDEX idx_foods_food_nm_kr (food_nm_kr)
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

select *
from users;

select *
from social_accounts;

select *
from user_profiles;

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