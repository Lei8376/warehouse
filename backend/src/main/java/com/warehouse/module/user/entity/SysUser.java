package com.warehouse.module.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
@Schema(description = "系统用户实体")
public class SysUser {

    @TableId(type = IdType.AUTO)
    @Schema(description = "用户ID")
    private Long id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "客户代码")
    private String customerCode;

    @Schema(description = "密码（加密存储）")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    @JsonIgnore
    @ToString.Exclude
    private String password;

    @Schema(description = "真实姓名")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String realName;

    @Schema(description = "手机号")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String phone;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime phoneVerifiedAt;
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer credentialVersion;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer modulePermissions;

    @Schema(description = "邮箱")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String email;

    @Schema(description = "角色：USER=普通用户, AGENT=货代, ADMIN=管理员")
    private String role;

    @Schema(description = "状态：1=正常, 0=禁用")
    private Integer status;

    @Schema(description = "头像URL")
    private String avatar;

    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginTime;

    @Schema(description = "最后登录IP")
    private String lastLoginIp;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    @TableLogic
    @Schema(description = "逻辑删除：0=正常, 1=已删除")
    private Integer deleted;
}
