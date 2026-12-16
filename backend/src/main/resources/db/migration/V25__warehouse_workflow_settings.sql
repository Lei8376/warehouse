CREATE TABLE warehouse_workflow_settings (
    id TINYINT NOT NULL PRIMARY KEY,
    package_sign_enabled BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO warehouse_workflow_settings (id, package_sign_enabled) VALUES (1, TRUE);
