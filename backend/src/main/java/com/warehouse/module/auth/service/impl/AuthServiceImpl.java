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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_BLACKLIST_PREFIX = "token:blacklist:";
    private static final long BLACKLIST_TTL = 86400L;

    private final SysUserMapper sysUserMapper;
    private final AgentMapper agentMapper;
    private final UserAgentBindMapper userAgentBindMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public LoginVO login(LoginRequest request, String clientIp) {
        SysUser user = sysUserMapper.findByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_ERROR);
        }
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        sysUserMapper.updateLoginInfo(user.getId(), LocalDateTime.now(), clientIp);

        String accessToken = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getUsername(), user.getRole());

        return LoginVO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(86400L)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(user.getRole())
                .build();
    }

    @Override
    public void logout(String token) {
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        addTokenToBlacklist(token);
        log.info("用户已退出登录，Token已加入黑名单");
    }

    @Override
    public LoginVO refreshToken(String refreshToken) {
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
        Long userId = jwtUtil.getUserIdFromToken(refreshToken);
        String username = jwtUtil.getUsernameFromToken(refreshToken);
        String role = jwtUtil.getRoleFromToken(refreshToken);

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        String newAccessToken = jwtUtil.generateToken(userId, username, role);
        String newRefreshToken = jwtUtil.generateRefreshToken(userId, username, role);

        // 旧 RefreshToken 加入黑名单
        addTokenToBlacklist(refreshToken);

        return LoginVO.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(86400L)
                .userId(userId)
                .username(username)
                .role(role)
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
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setRole("USER");
        user.setStatus(1);
        sysUserMapper.insert(user);
        user.setCustomerCode(generateCustomerCode(user.getId()));
        sysUserMapper.updateById(user);

        // 如果携带货代邀请码，则绑定货代关系
        if (request.getAgentCode() != null && !request.getAgentCode().isBlank()) {
            Agent agent = agentMapper.selectOne(
                    new LambdaQueryWrapper<Agent>()
                            .eq(Agent::getInviteCode, request.getAgentCode())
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

    private void addTokenToBlacklist(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(TOKEN_BLACKLIST_PREFIX + token, "1", BLACKLIST_TTL, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Redis unavailable, skip token blacklist write: {}", e.getMessage());
        }
    }
}
