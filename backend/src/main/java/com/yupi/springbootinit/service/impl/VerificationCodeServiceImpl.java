package com.yupi.springbootinit.service.impl;

import com.yupi.springbootinit.service.EmailService;
import com.yupi.springbootinit.service.VerificationCodeService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

/**
 * 验证码服务实现
 */
@Service
@Slf4j
public class VerificationCodeServiceImpl implements VerificationCodeService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private EmailService emailService;

    // Redis Key 前缀
    private static final String CODE_PREFIX = "verification:register:";
    private static final String SEND_COUNT_PREFIX = "verification:send_count:";
    private static final String RATE_LIMIT_PREFIX = "verification:rate_limit:";

    // 配置参数
    private static final int CODE_LENGTH = 6;  // 验证码长度
    private static final long CODE_EXPIRE_MINUTES = 10;  // 验证码过期时间（分钟）
    private static final long RATE_LIMIT_SECONDS = 60;  // 发送间隔限制（秒）
    private static final int MAX_SEND_COUNT_PER_HOUR = 5;  // 每小时最多发送次数
    private static final int MAX_VERIFY_ATTEMPTS = 3;  // 最大验证尝试次数

    private final SecureRandom random = new SecureRandom();

    @Override
    public boolean generateAndSendCode(String email) {
        // 检查发送频率限制
        if (!canSendCode(email)) {
            log.warn("验证码发送过于频繁，邮箱: {}", email);
            return false;
        }

        // 检查小时发送次数限制
        String sendCountKey = SEND_COUNT_PREFIX + email;
        String countStr = stringRedisTemplate.opsForValue().get(sendCountKey);
        int count = countStr != null ? Integer.parseInt(countStr) : 0;
        
        if (count >= MAX_SEND_COUNT_PER_HOUR) {
            log.warn("验证码发送次数超过每小时限制，邮箱: {}", email);
            return false;
        }

        // 生成6位数字验证码
        String code = generateCode();

        // 发送邮件
        boolean sent = emailService.sendVerificationCode(email, code);
        if (!sent) {
            log.error("验证码邮件发送失败，邮箱: {}", email);
            return false;
        }

        // 存储验证码到Redis
        String codeKey = CODE_PREFIX + email;
        String codeValue = code + ":0";  // 格式: code:验证尝试次数
        stringRedisTemplate.opsForValue().set(codeKey, codeValue, CODE_EXPIRE_MINUTES, TimeUnit.MINUTES);

        // 设置发送频率限制
        String rateLimitKey = RATE_LIMIT_PREFIX + email;
        stringRedisTemplate.opsForValue().set(rateLimitKey, "1", RATE_LIMIT_SECONDS, TimeUnit.SECONDS);

        // 增加小时发送计数
        stringRedisTemplate.opsForValue().increment(sendCountKey);
        stringRedisTemplate.expire(sendCountKey, 1, TimeUnit.HOURS);

        log.info("验证码已发送并存储到Redis，邮箱: {}", email);
        return true;
    }

    @Override
    public boolean validateCode(String email, String code) {
        if (email == null || code == null) {
            return false;
        }

        String codeKey = CODE_PREFIX + email;
        String storedValue = stringRedisTemplate.opsForValue().get(codeKey);

        if (storedValue == null) {
            log.warn("验证码不存在或已过期，邮箱: {}", email);
            return false;
        }

        // 解析存储的值：code:attempts
        String[] parts = storedValue.split(":");
        if (parts.length != 2) {
            log.error("Redis中存储的验证码格式错误，邮箱: {}", email);
            stringRedisTemplate.delete(codeKey);
            return false;
        }

        String storedCode = parts[0];
        int attempts = Integer.parseInt(parts[1]);

        // 检查尝试次数
        if (attempts >= MAX_VERIFY_ATTEMPTS) {
            log.warn("验证码验证次数超过限制，邮箱: {}", email);
            stringRedisTemplate.delete(codeKey);
            return false;
        }

        // 验证码错误
        if (!storedCode.equals(code)) {
            // 增加尝试次数
            attempts++;
            String newValue = storedCode + ":" + attempts;
            Long ttl = stringRedisTemplate.getExpire(codeKey, TimeUnit.SECONDS);
            if (ttl != null && ttl > 0) {
                stringRedisTemplate.opsForValue().set(codeKey, newValue, ttl, TimeUnit.SECONDS);
            }
            log.warn("验证码错误，邮箱: {}, 剩余尝试次数: {}", email, MAX_VERIFY_ATTEMPTS - attempts);
            return false;
        }

        // 验证成功，删除验证码
        stringRedisTemplate.delete(codeKey);
        log.info("验证码验证成功，邮箱: {}", email);
        return true;
    }

    @Override
    public boolean canSendCode(String email) {
        String rateLimitKey = RATE_LIMIT_PREFIX + email;
        return !Boolean.TRUE.equals(stringRedisTemplate.hasKey(rateLimitKey));
    }

    @Override
    public long getSecondsUntilNextSend(String email) {
        String rateLimitKey = RATE_LIMIT_PREFIX + email;
        Long ttl = stringRedisTemplate.getExpire(rateLimitKey, TimeUnit.SECONDS);
        return ttl != null && ttl > 0 ? ttl : 0;
    }

    /**
     * 生成随机数字验证码
     */
    private String generateCode() {
        int min = (int) Math.pow(10, CODE_LENGTH - 1);
        int max = (int) Math.pow(10, CODE_LENGTH) - 1;
        int code = min + random.nextInt(max - min + 1);
        return String.valueOf(code);
    }
}
