-- 기존 DB에 user_profiles 테이블 추가 (users 테이블이 이미 있는 경우 실행)
USE medimeal;

CREATE TABLE IF NOT EXISTS user_profiles (
  id             BIGINT        NOT NULL,
  nickname       VARCHAR(50)            DEFAULT NULL,
  phone          VARCHAR(20)            DEFAULT NULL,
  birth_date     DATE                   DEFAULT NULL,
  gender         VARCHAR(10)            DEFAULT NULL,
  height         DECIMAL(5,2)           DEFAULT NULL,
  weight         DECIMAL(5,2)           DEFAULT NULL,
  activity_level VARCHAR(20)            DEFAULT NULL,
  health_goal    VARCHAR(20)            DEFAULT NULL,
  allergy        TEXT                   DEFAULT NULL,
  contact_email  VARCHAR(255)           DEFAULT NULL,
  updated_at     DATETIME               DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_profile_user FOREIGN KEY (id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- user_profiles 테이블이 이미 있는 경우 contact_email 컬럼만 추가
ALTER TABLE user_profiles ADD COLUMN IF NOT EXISTS contact_email VARCHAR(255) DEFAULT NULL AFTER allergy;
