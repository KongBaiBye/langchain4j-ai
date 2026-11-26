package com.xq.knowledge.service.console;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.ChatSession;
import com.xq.knowledge.mapper.ChatSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/** 控制台提问条数：登录会话累计 + 游客累计。 */
@Component
@RequiredArgsConstructor
public class ConsoleQuestionStats {

    /** 游客提问累计键 */
    public static final String GUEST_QUESTION_KEY = "console:guest_questions";

    private final ChatSessionMapper sessionMapper;
    private final StringRedisTemplate redisTemplate;

    /** 登录会话 question_count 合计，加上游客 Redis 计数 */
    public long total() {
        return sessionQuestions() + guestQuestions();
    }

    /** 游客提问 +1 */
    public void incrementGuest() {
        redisTemplate.opsForValue().increment(GUEST_QUESTION_KEY);
    }

    private long sessionQuestions() {
        List<Object> rows = sessionMapper.selectObjs(Wrappers.<ChatSession>query()
                .select("ifnull(sum(question_count), 0)"));
        if (rows == null || rows.isEmpty() || rows.get(0) == null) {
            return 0;
        }
        return ((Number) rows.get(0)).longValue();
    }

    private long guestQuestions() {
        String value = redisTemplate.opsForValue().get(GUEST_QUESTION_KEY);
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
