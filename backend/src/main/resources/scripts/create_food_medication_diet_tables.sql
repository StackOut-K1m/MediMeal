USE medimeal;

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
