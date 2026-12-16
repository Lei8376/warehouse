package com.warehouse.module.user.account;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.security.CompanyModule;
import com.warehouse.module.user.entity.SysUser;
import com.warehouse.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class SelfAccountService {
    private final SysUserMapper users;
    private final PasswordEncoder encoder;
    private final PhoneVerification phones;

    public record Profile(String username, String role, String realName, String email, String phone,
                          boolean phoneVerified, boolean smsAvailable) {}

    public record Access(Long userId, String username, String realName, String role,
                         java.util.List<CompanyModule> modules) {}

    public Access access(long userId) {
        SysUser user = requireActive(users.selectById(userId));
        return new Access(user.getId(), user.getUsername(), user.getRealName(),
                user.getRole(), CompanyModule.assignedTo(user));
    }

    public Profile profile(long userId) {
        return view(requireActive(users.selectById(userId)));
    }

    @Transactional
    public Profile updateProfile(long userId, String realName, String email) {
        SysUser user = lock(userId);
        users.update(null, new LambdaUpdateWrapper<SysUser>().eq(SysUser::getId, userId)
                .set(SysUser::getRealName, trimmedOrNull(realName)).set(SysUser::getEmail, trimmedOrNull(email)));
        user.setRealName(trimmedOrNull(realName));
        user.setEmail(trimmedOrNull(email));
        return view(user);
    }

    @Transactional
    public void changePassword(long userId, String currentPassword, String newPassword) {
        SysUser user = lock(userId);
        requirePassword(user, currentPassword);
        if (newPassword.isBlank() || newPassword.codePointCount(0, newPassword.length()) < 8
                || newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("新密码至少 8 个字符，且最多 72 个 UTF-8 字节");
        }
        if (encoder.matches(newPassword, user.getPassword())) throw new BusinessException("新密码需与当前密码不同");
        users.replacePassword(userId, encoder.encode(newPassword));
    }

    public void sendPhoneCode(long userId, String currentPassword, String phone) {
        phones.requireAvailable();
        SysUser user = requireActive(users.selectById(userId));
        requirePassword(user, currentPassword);
        requireAvailablePhone(user, phone);
        phones.send(userId, user.getCredentialVersion(), phone);
    }

    @Transactional
    public Profile updatePhone(long userId, String currentPassword, String phone, String code) {
        phones.requireAvailable();
        SysUser user = lock(userId);
        requirePassword(user, currentPassword);
        requireAvailablePhone(user, phone);
        phones.verify(userId, user.getCredentialVersion(), phone, code);
        LocalDateTime verifiedAt = LocalDateTime.now();
        try {
            users.update(null, new LambdaUpdateWrapper<SysUser>().eq(SysUser::getId, userId)
                    .set(SysUser::getPhone, phone).set(SysUser::getPhoneVerifiedAt, verifiedAt));
        } catch (DuplicateKeyException e) {
            throw new BusinessException("这个手机号已绑定其他账号");
        }
        user.setPhone(phone);
        user.setPhoneVerifiedAt(verifiedAt);
        return view(user);
    }

    private void requireAvailablePhone(SysUser user, String phone) {
        if (phone.equals(user.getPhone()) && user.getPhoneVerifiedAt() != null) {
            throw new BusinessException("该手机号已完成验证");
        }
        if (users.exists(new LambdaQueryWrapper<SysUser>().eq(SysUser::getPhone, phone)
                .isNotNull(SysUser::getPhoneVerifiedAt).ne(SysUser::getId, user.getId()))) {
            throw new BusinessException("这个手机号已绑定其他账号");
        }
    }

    private SysUser lock(long id) {
        return requireActive(users.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getId, id).last("FOR UPDATE")));
    }

    private SysUser requireActive(SysUser user) {
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        return user;
    }

    private void requirePassword(SysUser user, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72 || !encoder.matches(password, user.getPassword())) {
            throw new BusinessException("当前密码不正确");
        }
    }

    private Profile view(SysUser user) {
        return new Profile(user.getUsername(), user.getRole(), user.getRealName(), user.getEmail(), user.getPhone(),
                user.getPhoneVerifiedAt() != null, phones.available());
    }

    private String trimmedOrNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
