package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.common.Pages;
import com.xq.knowledge.domain.ChatTokenUsage;
import com.xq.knowledge.domain.vo.ModelUsageLogVo;
import com.xq.knowledge.mapper.ChatTokenUsageMapper;
import com.xq.knowledge.service.ChatTokenUsageService;
import dev.langchain4j.model.openai.OpenAiTokenUsage;
import dev.langchain4j.model.output.TokenUsage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 聊天 token 用量与模型使用日志。 */
@Service
@RequiredArgsConstructor
public class ChatTokenUsageServiceImpl implements ChatTokenUsageService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ChatTokenUsageMapper usageMapper;

    @Override
    public void record(TokenUsage usage, String modelName, boolean stream, Long firstTokenMs, Long durationMs) {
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
        row.setModelName(StringUtils.hasText(modelName) ? modelName.trim() : null);
        row.setStream(stream ? "1" : "0");
        row.setFirstTokenMs(firstTokenMs);
        row.setDurationMs(durationMs);
        row.setCreateTime(LocalDateTime.now());
        usageMapper.insert(row);
    }

    @Override
    public long total() {
        List<Object> rows = usageMapper.selectObjs(Wrappers.<ChatTokenUsage>query().select("ifnull(sum(total_tokens), 0)"));
        if (rows == null || rows.isEmpty() || rows.get(0) == null) {
            return 0;
        }
        return ((Number) rows.get(0)).longValue();
    }

    @Override
    public PageResult<ModelUsageLogVo> list(Long page, Long size, String modelName, Boolean stream) {
        Page<ChatTokenUsage> result = usageMapper.selectPage(
                Pages.of(page, size),
                Wrappers.<ChatTokenUsage>lambdaQuery()
                        .like(StringUtils.hasText(modelName), ChatTokenUsage::getModelName, modelName == null ? null : modelName.trim())
                        .eq(stream != null, ChatTokenUsage::getStream, stream == null ? null : (stream ? "1" : "0"))
                        .orderByDesc(ChatTokenUsage::getCreateTime));
        return PageResult.of(result, this::toVo);
    }

    private ModelUsageLogVo toVo(ChatTokenUsage row) {
        Double tokensPerSecond = null;
        if (row.getDurationMs() != null && row.getDurationMs() > 0 && row.getOutputTokens() != null) {
            tokensPerSecond = row.getOutputTokens() * 1000.0 / row.getDurationMs();
        }
        return new ModelUsageLogVo(
                String.valueOf(row.getUsageId()),
                row.getCreateTime() == null ? null : TIME.format(row.getCreateTime()),
                row.getModelName(),
                "1".equals(row.getStream()),
                row.getInputTokens(),
                row.getOutputTokens(),
                row.getCacheHitTokens(),
                row.getFirstTokenMs(),
                row.getDurationMs(),
                tokensPerSecond);
    }

    private static int cacheHit(TokenUsage usage, int input) {
        if (!(usage instanceof OpenAiTokenUsage openAi) || openAi.inputTokensDetails() == null) {
            return 0;
        }
        return Math.min(count(openAi.inputTokensDetails().cachedTokens()), input);
    }

    private static int count(Integer value) {
        return value == null || value < 0 ? 0 : value;
    }
}
