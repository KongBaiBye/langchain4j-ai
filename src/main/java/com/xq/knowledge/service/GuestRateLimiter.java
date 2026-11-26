package com.xq.knowledge.service;

import com.xq.knowledge.common.TooManyRequestsException;
import com.xq.knowledge.config.GuestLimitProperties;
import com.xq.knowledge.utils.ClientIp;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 游客提问与人工跟进的 Redis 计数限流；上限优先读参数设置。 */
@Service
@RequiredArgsConstructor
public class GuestRateLimiter {

    public static final String KEY_CHAT_PER_MINUTE = "guest.limit.chat-per-minute";
    public static final String KEY_CHAT_PER_DAY = "guest.limit.chat-per-day";
    public static final String KEY_FOLLOW_PHONE_PER_DAY = "guest.limit.follow-up-per-phone-per-day";
    public static final String KEY_FOLLOW_IP_PER_DAY = "guest.limit.follow-up-per-ip-per-day";

    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final StringRedisTemplate redisTemplate;
    private final GuestLimitProperties defaults;
    private final ConfigService configService;

    /** 游客提问：按 IP 限制每分钟与每天次数 */
    public void checkChat(String ip) {
        String client = normalizeIp(ip);
        LocalDateTime now = LocalDateTime.now();
        hit("guest:limit:chat:min:" + client + ":" + now.format(MINUTE),
                configService.intValue(KEY_CHAT_PER_MINUTE, defaults.getChatPerMinute()),
                Duration.ofMinutes(2),
                "提问太频繁，请稍后再试");
        hit("guest:limit:chat:day:" + client + ":" + now.toLocalDate().format(DAY),
                configService.intValue(KEY_CHAT_PER_DAY, defaults.getChatPerDay()),
                Duration.ofDays(2),
                "今日提问次数已用完，请明天再试");
    }

    /** 游客人工跟进：按手机号与 IP 限制每天次数 */
    public void checkFollowUp(String phone, String ip) {
        LocalDate today = LocalDate.now();
        String day = today.format(DAY);
        hit("guest:limit:follow:phone:" + phone + ":" + day,
                configService.intValue(KEY_FOLLOW_PHONE_PER_DAY, defaults.getFollowUpPerPhonePerDay()),
                Duration.ofDays(2),
                "该手机号今日登记次数已用完");
        String client = normalizeIp(ip);
        if (!client.isEmpty()) {
            hit("guest:limit:follow:ip:" + client + ":" + day,
                    configService.intValue(KEY_FOLLOW_IP_PER_DAY, defaults.getFollowUpPerIpPerDay()),
                    Duration.ofDays(2),
                    "今日登记次数已用完，请明天再试");
        }
    }

    private void hit(String key, int max, Duration ttl, String message) {
        if (max <= 0) {
            return;
        }
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, ttl);
        }
        if (count != null && count > max) {
            throw new TooManyRequestsException(message);
        }
    }

    private static String normalizeIp(String ip) {
        if (ip == null || ip.isBlank()) {
            String current = ClientIp.current();
            return current.isBlank() ? "unknown" : current;
        }
        return ip.trim();
    }
}
