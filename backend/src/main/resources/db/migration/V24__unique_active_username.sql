ALTER TABLE sys_user
    ADD COLUMN active_username VARCHAR(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
        GENERATED ALWAYS AS (CASE WHEN deleted = 0 THEN username ELSE NULL END) STORED,
    ADD UNIQUE KEY uk_sys_user_active_username (active_username),
    DROP INDEX uk_username;
