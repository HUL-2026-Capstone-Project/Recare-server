-- Run manually before deploying the application. Production Hibernate uses ddl-auto=validate.
-- MySQL 8; explicit utf8mb4 keeps future user-facing text safe even though these columns are booleans.

ALTER TABLE terms_agreements
    ADD COLUMN is_agreed TINYINT(1) NOT NULL DEFAULT 1 AFTER terms_version;

CREATE TABLE user_notification_settings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    push_enabled TINYINT(1) NOT NULL DEFAULT 1,
    case_enabled TINYINT(1) NOT NULL DEFAULT 1,
    doc_enabled TINYINT(1) NOT NULL DEFAULT 1,
    pay_enabled TINYINT(1) NOT NULL DEFAULT 1,
    info_enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_notification_settings_user UNIQUE (user_id),
    CONSTRAINT fk_notification_settings_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Existing accounts receive the documented defaults. Marketing is derived from the latest consent history.
INSERT IGNORE INTO user_notification_settings (user_id)
SELECT id FROM users;
