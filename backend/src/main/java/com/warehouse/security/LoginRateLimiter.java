package com.warehouse.security;

import cn.hutool.crypto.digest.DigestUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class LoginRateLimiter {
    public static final int WINDOW_SECONDS = 300;
    private static final DefaultRedisScript<Long> INCREMENT = new DefaultRedisScript<>("""
            local attempts = redis.call('INCR', KEYS[1])
            if attempts == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
            return attempts
            """, Long.class);

    private final StringRedisTemplate redis;

    public boolean allows(String username, String address) {
        return withinLimit("ip", address, 60)
                && withinLimit("account", username.strip().toLowerCase(Locale.ROOT), 10);
    }

    private boolean withinLimit(String scope, String value, int limit) {
        String key = "auth:login:" + scope + ":" + DigestUtil.sha256Hex(value);
        Long attempts = redis.execute(INCREMENT, List.of(key), Integer.toString(WINDOW_SECONDS));
        return attempts != null && attempts <= limit;
    }
}
