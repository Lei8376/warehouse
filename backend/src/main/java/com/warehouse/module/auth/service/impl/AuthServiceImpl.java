package com.warehouse.module.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.agent.entity.Agent;
import com.warehouse.module.agent.entity.UserAgentBind;
import com.warehouse.module.agent.mapper.AgentMapper;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.auth.dto.LoginRequest;
import com.warehouse.module.auth.dto.RegisterRequest;
import com.warehouse.module.auth.service.AuthService;
import com.warehouse.module.auth.vo.LoginVO;
import com.warehouse.module.user.entity.SysUser;
import com.warehouse.module.user.mapper.SysUserMapper;
import com.warehouse.security.JwtUtil;
import com.warehouse.security.CompanyModule;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_BLACKLIST_PREFIX = "token:blacklist:";

    private final SysUserMapper sysUserMapper;
    private final AgentMapper agentMapper;
    private final UserAgentBindMapper userAgentBindMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public LoginVO login(LoginRequest request, String clientIp) {
        SysUser user = sysUserMapper.findByUsername(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_ERROR.getCode(), "用户名或密码错误");
        }
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        sysUserMapper.updateLoginInfo(user.getId(), LocalDateTime.now(), clientIp);

        String accessToken = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole(), user.getCredentialVersion());
        return LoginVO.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.accessLifetimeSeconds(user.getRole()))
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(user.getRole())
                .modules(CompanyModule.assignedTo(user))
                .build();
    }

    @Override
    public void logout(String token) {
        if (token == null || token.isBlank()) return;
        Claims claims;
        try {
            claims = jwtUtil.parseToken(token);
        } catch (JwtException | IllegalArgumentException e) {
            return;
        }
        long remaining = Math.max(1, (claims.getExpiration().getTime() - System.currentTimeMillis() + 999) / 1000);
        redisTemplate.opsForValue().set(TOKEN_BLACKLIST_PREFIX + token, "1", remaining, TimeUnit.SECONDS);
    }

    @Override
    public LoginVO refreshToken(String refreshToken) {
        Claims claims;
        Long userId;
        try {
            claims = jwtUtil.parseToken(refreshToken);
            userId = Long.valueOf(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
        if (!Boolean.TRUE.equals(claims.get("refresh", Boolean.class))) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())
                || !Integer.valueOf(JwtUtil.credentialVersion(claims)).equals(user.getCredentialVersion())) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
        long remaining = Math.max(1, (claims.getExpiration().getTime() - System.currentTimeMillis() + 999) / 1000);
        Boolean consumed = redisTemplate.opsForValue().setIfAbsent(TOKEN_BLACKLIST_PREFIX + refreshToken,
                "1", remaining, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(consumed)) throw new BusinessException(ErrorCode.TOKEN_INVALID);
        String newAccessToken = jwtUtil.generateToken(userId, user.getUsername(), user.getRole(), user.getCredentialVersion());
        String newRefreshToken = jwtUtil.generateRefreshToken(userId, user.getUsername(), user.getRole(), user.getCredentialVersion());

        return LoginVO.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.accessLifetimeSeconds(user.getRole()))
                .userId(userId)
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(user.getRole())
                .modules(CompanyModule.assignedTo(user))
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest request) {
        // 检查用户名是否已存在
        SysUser existing = sysUserMapper.findByUsername(request.getUsername());
        if (existing != null) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName() == null || request.getRealName().isBlank() ? null : request.getRealName().strip());
        user.setPhone(request.getPhone() == null || request.getPhone().isBlank() ? null : request.getPhone());
        user.setRole("USER");
        user.setStatus(1);
        try {
            sysUserMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }
        user.setCustomerCode(generateCustomerCode(user.getId()));
        sysUserMapper.updateById(user);

        // 如果携带货代邀请码，则绑定货代关系
        if (request.getAgentCode() != null && !request.getAgentCode().isBlank()) {
            Agent agent = agentMapper.selectOne(
                    new LambdaQueryWrapper<Agent>()
                            .eq(Agent::getInviteCode, request.getAgentCode().strip())
                            .eq(Agent::getStatus, 1)
            );
            if (agent == null) {
                throw new BusinessException(ErrorCode.AGENT_NOT_FOUND);
            }
            UserAgentBind bind = new UserAgentBind();
            bind.setUserId(user.getId());
            bind.setAgentId(agent.getId());
            userAgentBindMapper.insert(bind);
        }
    }

    private String generateCustomerCode(Long userId) {
        return "CUST" + String.format("%06d", userId);
    }
}
