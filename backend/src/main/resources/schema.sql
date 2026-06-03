-- ============================================================
--  MediMeal DB 초기 스키마
--  대상 DB : medimeal
--  문자셋  : utf8mb4 / utf8mb4_unicode_ci
-- ============================================================

CREATE DATABASE IF NOT EXISTS medimeal
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE medimeal;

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

select *
from users;

select *
from social_accounts;

select *
from user_profiles;