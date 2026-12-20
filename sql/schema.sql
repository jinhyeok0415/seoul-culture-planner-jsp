-- 서울결 (Seoul Culture Planner) - JSP 버전 테이블 정의 (MySQL 8.0, utf8mb4)
-- DB 이름은 포함하지 않는다: 앱 DB(seoulgyeol)와 JUnit 테스트 DB(seoulgyeol_test)에 같은 정의를 적용하기 위함.
-- 배포용 단일 파일(sql/seoulgyeol.sql)은 이 파일 + sample_data.sql 을 합쳐 만든다.
-- React 버전(Supabase/PostgreSQL)과 같은 구조: users(=profiles) / events / plans / favorites / reviews

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS reviews;
DROP TABLE IF EXISTS favorites;
DROP TABLE IF EXISTS plans;
DROP TABLE IF EXISTS events;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- 회원 (비밀번호는 BCrypt 해시만 저장한다)
CREATE TABLE users (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  email          VARCHAR(190) NOT NULL,
  password_hash  VARCHAR(100) NOT NULL,
  nickname       VARCHAR(20)  NOT NULL,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 문화행사 (서울 열린데이터광장 culturalEventInfo 를 수집해 저장)
CREATE TABLE events (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  external_id  VARCHAR(30)   NOT NULL COMMENT 'API HMPG_ADDR 의 cultcode',
  category     VARCHAR(50)   NOT NULL DEFAULT '' COMMENT 'CODENAME',
  district     VARCHAR(30)   NOT NULL DEFAULT '' COMMENT 'GUNAME',
  title        VARCHAR(500)  NOT NULL,
  start_date   DATE          NOT NULL,
  end_date     DATE          NOT NULL,
  place        VARCHAR(500)  NOT NULL DEFAULT '',
  org_name     VARCHAR(500)  NOT NULL DEFAULT '',
  target       TEXT          NOT NULL COMMENT 'USE_TRGT',
  fee_text     TEXT          NOT NULL COMMENT 'USE_FEE',
  is_free      TINYINT(1)    NOT NULL DEFAULT 0,
  image_url    VARCHAR(1000)  NULL,
  link_url     VARCHAR(1000)  NULL,
  lat          DOUBLE        NULL,
  lng          DOUBLE        NULL,
  run_time     TEXT          NOT NULL COMMENT 'PRO_TIME',
  performer    TEXT          NOT NULL COMMENT 'PLAYER',
  program      TEXT          NOT NULL,
  description  TEXT          NOT NULL COMMENT 'ETC_DESC',
  synced_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_events_external (external_id),
  KEY idx_events_category (category),
  KEY idx_events_district (district),
  KEY idx_events_start (start_date),
  KEY idx_events_end (end_date),
  KEY idx_events_title (title(100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 내 일정 (로그인 사용자 전용 CRUD)
CREATE TABLE plans (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL,
  event_id    BIGINT       NOT NULL,
  visit_date  DATE         NULL,
  memo        VARCHAR(500) NOT NULL DEFAULT '',
  status      VARCHAR(10)  NOT NULL DEFAULT 'PLANNED',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_plans_user_event (user_id, event_id),
  KEY idx_plans_user (user_id),
  CONSTRAINT fk_plans_user  FOREIGN KEY (user_id)  REFERENCES users  (id) ON DELETE CASCADE,
  CONSTRAINT fk_plans_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
  CONSTRAINT chk_plans_status CHECK (status IN ('PLANNED', 'DONE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 찜 (추가 기능)
CREATE TABLE favorites (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  user_id     BIGINT   NOT NULL,
  event_id    BIGINT   NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_fav_user_event (user_id, event_id),
  CONSTRAINT fk_fav_user  FOREIGN KEY (user_id)  REFERENCES users  (id) ON DELETE CASCADE,
  CONSTRAINT fk_fav_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 후기 (추가 기능)
CREATE TABLE reviews (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL,
  event_id    BIGINT       NOT NULL,
  rating      TINYINT      NOT NULL,
  comment     VARCHAR(300) NOT NULL DEFAULT '',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_rev_user_event (user_id, event_id),
  CONSTRAINT fk_rev_user  FOREIGN KEY (user_id)  REFERENCES users  (id) ON DELETE CASCADE,
  CONSTRAINT fk_rev_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
  CONSTRAINT chk_rev_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
