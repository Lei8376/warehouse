package com.warehouse.module.user.account;

import com.warehouse.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
class PhoneVerification {
    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration SEND_LIMIT = Duration.ofSeconds(60);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DefaultRedisScript<Long> FINISH = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            if ARGV[2] == '1' then
                redis.call('DEL', KEYS[1], KEYS[2])
                return 1
            end
            local attempts = redis.call('INCR', KEYS[2])
            if attempts == 1 then redis.call('PEXPIRE', KEYS[2], redis.call('PTTL', KEYS[1])) end
            if attempts >= 5 then redis.call('DEL', KEYS[1], KEYS[2]) end
            return -1
            """, Long.class);

    private final ObjectProvider<PhoneCodeSender> sender;
    private final StringRedisTemplate redis;
    private final PasswordEncoder encoder;

    boolean available() {
        return sender.getIfAvailable() != null;
    }

    void requireAvailable() {
        if (!available()) throw new BusinessException("短信服务暂未开通，暂时无法更换手机号");
    }

    void send(long userId, int version, String phone) {
        PhoneCodeSender provider = sender.getIfAvailable();
        if (provider == null) throw new BusinessException("短信服务暂未开通，暂时无法更换手机号");
        boolean allowed = Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(
                "account:phone:cooldown:user:" + userId, "1", SEND_LIMIT));
        if (!allowed || !Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(
                "account:phone:cooldown:number:" + phone, "1", SEND_LIMIT))) {
            throw new BusinessException("验证码发送过于频繁，请一分钟后再试");
        }
        // Limit daily volume per account and destination without storing the code in plaintext.
        limitDaily("account:phone:daily:user:" + userId);
        limitDaily("account:phone:daily:number:" + phone);
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        String key = key(userId);
        String challenge = version + ":" + phone + ":" + encoder.encode(code);
        redis.delete(List.of(key, key + ":attempts"));
        redis.opsForValue().set(key, challenge, CODE_TTL);
        try {
            provider.sendChangePhoneCode(phone, code);
        } catch (RuntimeException e) {
            redis.delete(key);
            throw new BusinessException("验证码发送未成功，请稍后再试");
        }
    }

    void verify(long userId, int version, String phone, String code) {
        requireAvailable();
        String key = key(userId);
        String challenge = redis.opsForValue().get(key);
        String prefix = version + ":" + phone + ":";
        if (challenge == null || !challenge.startsWith(prefix)) {
            throw new BusinessException("验证码已失效，请重新发送");
        }
        boolean matches = encoder.matches(code, challenge.substring(prefix.length()));
        Long result = redis.execute(FINISH, List.of(key, key + ":attempts"), challenge, matches ? "1" : "0");
        if (!Long.valueOf(1).equals(result)) throw new BusinessException("验证码错误或已失效");
    }

    private void limitDaily(String key) {
        Long attempts = redis.opsForValue().increment(key);
        if (Long.valueOf(1).equals(attempts)) redis.expire(key, Duration.ofHours(24));
        if (attempts == null || attempts > 10) throw new BusinessException("验证码发送次数已达上限，请明天再试");
    }

    private String key(long userId) {
        return "account:phone:challenge:" + userId;
    }
}
