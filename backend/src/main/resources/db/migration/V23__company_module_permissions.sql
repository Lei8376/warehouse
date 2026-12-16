ALTER TABLE sys_user ADD COLUMN module_permissions INT NOT NULL DEFAULT 0
    COMMENT '公司员工权限位：1集运发货，2财务，4人员权限';
