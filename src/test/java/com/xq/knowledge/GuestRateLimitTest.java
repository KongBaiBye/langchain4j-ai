package com.xq.knowledge;

import com.xq.knowledge.config.GuestLimitProperties;
import com.xq.knowledge.service.GuestRateLimiter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 游客提问按 IP 限流 */
@SpringBootTest
class GuestRateLimitTest {

    @Autowired
    private GuestRateLimiter guestRateLimiter;

    @Autowired
    private GuestLimitProperties limits;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @AfterEach
    void cleanup() {
        Set<String> keys = redisTemplate.keys("guest:limit:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    /** 超过每分钟上限应被拒绝 */
    @Test
    void chatRejectsWhenOverPerMinute() {
        String ip = "203.0.113.9";
        int max = limits.getChatPerMinute();
        for (int i = 0; i < max; i++) {
            assertDoesNotThrow(() -> guestRateLimiter.checkChat(ip));
        }
        assertThrows(com.xq.knowledge.common.TooManyRequestsException.class,
                () -> guestRateLimiter.checkChat(ip));
    }
}
