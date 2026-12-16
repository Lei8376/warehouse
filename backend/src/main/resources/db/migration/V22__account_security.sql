ALTER TABLE sys_user
    ADD COLUMN credential_version INT NOT NULL DEFAULT 0,
    ADD COLUMN phone_verified_at DATETIME NULL,
    ADD COLUMN verified_phone VARCHAR(20) GENERATED ALWAYS AS
        (CASE WHEN deleted = 0 AND phone_verified_at IS NOT NULL THEN phone ELSE NULL END) STORED,
    ADD UNIQUE KEY uk_sys_user_verified_phone (verified_phone);
