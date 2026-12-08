package com.xq.knowledge.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/** 登录失败次数锁定，防爆破 */
@Service
@RequiredArgsConstructor
public class LoginLockService {

    /** 连续失败次数上限的参数键 */
    public static final String KEY_MAX_FAILURES = "login.lock.max-failures";
    /** 锁定分钟数的参数键 */
    public static final String KEY_MINUTES = "login.lock.minutes";

    private static final int DEFAULT_MAX = 5;
    private static final int DEFAULT_MINUTES = 15;

    private final StringRedisTemplate redisTemplate;
    private final ConfigService configService;

    /** 已锁定则抛错 */
    public void assertNotLocked(String userName) {
        String key = lockKey(userName);
        Long ttl = redisTemplate.getExpire(key);
        if (ttl != null && ttl > 0) {
            throw new IllegalArgumentException("登录失败次数过多，请 " + ttl + " 秒后再试");
        }
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            throw new IllegalArgumentException("登录失败次数过多，请稍后再试");
        }
    }

    /** 失败一次；达到上限则锁定 */
    public void onFailure(String userName) {
        String account = normalize(userName);
        if (account.isEmpty()) {
            return;
        }
        int max = configService.intValue(KEY_MAX_FAILURES, DEFAULT_MAX);
        int minutes = Math.max(1, configService.intValue(KEY_MINUTES, DEFAULT_MINUTES));
        if (max <= 0) {
            return;
        }
        String failKey = failKey(account);
        Long count = redisTemplate.opsForValue().increment(failKey);
        if (count != null && count == 1L) {
            redisTemplate.expire(failKey, Duration.ofMinutes(minutes));
        }
        if (count != null && count >= max) {
            redisTemplate.opsForValue().set(lockKey(account), "1", Duration.ofMinutes(minutes));
            redisTemplate.delete(failKey);
        }
    }

    /** 登录成功清除计数与锁 */
    public void onSuccess(String userName) {
        String account = normalize(userName);
        if (account.isEmpty()) {
            return;
        }
        redisTemplate.delete(failKey(account));
        redisTemplate.delete(lockKey(account));
    }

    /** 失败计数 Redis 键 */
    private static String failKey(String userName) {
        return "login:fail:" + userName;
    }

    /** 锁定标记 Redis 键 */
    private static String lockKey(String userName) {
        return "login:lock:" + userName;
    }

    /** 账号规范化：去空白并转小写 */
    private static String normalize(String userName) {
        return userName == null ? "" : userName.trim().toLowerCase();
    }
}
