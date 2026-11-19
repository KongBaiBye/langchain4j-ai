package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.ChatTokenUsage;
import com.xq.knowledge.mapper.ChatTokenUsageMapper;
import com.xq.knowledge.service.ChatTokenUsageService;
import dev.langchain4j.model.openai.OpenAiTokenUsage;
import dev.langchain4j.model.output.TokenUsage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** 聊天 token 用量的记录与汇总。 */
@Service
@RequiredArgsConstructor
public class ChatTokenUsageServiceImpl implements ChatTokenUsageService {

    private final ChatTokenUsageMapper usageMapper;

    /** 记下模型这次返回的用量 */
    @Override
    public void record(TokenUsage usage) {
        int input = count(usage == null ? null : usage.inputTokenCount());
        int output = count(usage == null ? null : usage.outputTokenCount());
        int cacheHit = cacheHit(usage, input);
        int total = usage == null || usage.totalTokenCount() == null ? input + output : usage.totalTokenCount();
        if (total <= 0 && input <= 0 && output <= 0) {
            return;
        }
        ChatTokenUsage row = new ChatTokenUsage();
        row.setInputTokens(input);
        row.setOutputTokens(output);
        row.setCacheHitTokens(cacheHit);
        row.setTotalTokens(Math.max(total, input + output));
        row.setCreateTime(LocalDateTime.now());
        usageMapper.insert(row);
    }

    /** 全部已记录提问的 token 合计 */
    @Override
    public long total() {
        List<Object> rows = usageMapper.selectObjs(Wrappers.<ChatTokenUsage>query().select("ifnull(sum(total_tokens), 0)"));
        if (rows == null || rows.isEmpty() || rows.get(0) == null) {
            return 0;
        }
        return ((Number) rows.get(0)).longValue();
    }

    /** 缓存命中是输入的一部分，不超过本次输入 */
    private static int cacheHit(TokenUsage usage, int input) {
        if (!(usage instanceof OpenAiTokenUsage openAi) || openAi.inputTokensDetails() == null) {
            return 0;
        }
        return Math.min(count(openAi.inputTokensDetails().cachedTokens()), input);
    }

    /** 空或负数按 0 计 */
    private static int count(Integer value) {
        return value == null || value < 0 ? 0 : value;
    }
}
