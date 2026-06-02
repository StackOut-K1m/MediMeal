-- ============================================================
--  MediMeal DB 초기 스키마
--  대상 DB : medimeal
--  문자셋  : utf8mb4 / utf8mb4_unicode_ci
-- ============================================================

CREATE DATABASE IF NOT EXISTS medimeal
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE medimeal;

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
-- 2. social_accounts  (카카오·네이버·구글 연동 정보)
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
