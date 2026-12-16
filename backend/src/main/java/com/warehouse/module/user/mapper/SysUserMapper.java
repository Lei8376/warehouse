package com.warehouse.module.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("SELECT * FROM sys_user WHERE active_username = #{username}")
    SysUser findByUsername(@Param("username") String username);

    @Select("SELECT id, username, role, status, credential_version, module_permissions FROM sys_user WHERE id = #{id} AND deleted = 0")
    SysUser getSessionAccount(@Param("id") Long id);

    @Select("SELECT * FROM sys_user WHERE phone = #{phone} AND deleted = 0")
    SysUser findByPhone(@Param("phone") String phone);

    @Select("SELECT * FROM sys_user WHERE customer_code = #{customerCode} AND deleted = 0 LIMIT 1")
    SysUser findByCustomerCode(@Param("customerCode") String customerCode);

    @Update("""
            UPDATE sys_user SET password = #{newHash}, credential_version = credential_version + 1
            WHERE id = #{id} AND deleted = 0
            """)
    int replacePassword(@Param("id") Long id, @Param("newHash") String newHash);

    @Update("UPDATE sys_user SET last_login_time = #{loginTime}, last_login_ip = #{loginIp} WHERE id = #{userId}")
    void updateLoginInfo(@Param("userId") Long userId,
                         @Param("loginTime") LocalDateTime loginTime,
                         @Param("loginIp") String loginIp);
}
