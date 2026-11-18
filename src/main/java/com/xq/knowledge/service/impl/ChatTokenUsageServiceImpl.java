package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.ChatTokenUsage;
import com.xq.knowledge.mapper.ChatTokenUsageMapper;
import com.xq.knowledge.service.ChatTokenUsageService;
import dev.langchain4j.model.openai.OpenAiTokenUsage;
import dev.langchain4j.model.output.TokenUsage;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatTokenUsageServiceImpl implements ChatTokenUsageService {

    private final ChatTokenUsageMapper usageMapper;
    private final JdbcTemplate jdbc;

    /** 用量从这次开始记，表不存在时建出来 */
    @PostConstruct
    void createTable() {
        jdbc.execute("""
                create table if not exists chat_token_usage (
                    usage_id bigint not null comment '用量主键',
                    input_tokens int not null comment '输入 token',
                    output_tokens int not null comment '输出 token',
                    cache_hit_tokens int not null default 0 comment '缓存命中 token',
                    total_tokens int not null comment '本次合计 token',
                    create_time datetime not null comment '记录时间',
                    primary key (usage_id)
                ) engine=innodb comment='提问 token 用量'
                """);
        Integer cacheColumn = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where table_schema = database()
                  and table_name = 'chat_token_usage'
                  and column_name = 'cache_hit_tokens'
                """, Integer.class);
        if (cacheColumn == null || cacheColumn == 0) {
            jdbc.execute("""
                    alter table chat_token_usage
                    add column cache_hit_tokens int not null default 0 comment '缓存命中 token' after output_tokens
                    """);
        }
    }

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

    private static int count(Integer value) {
        return value == null || value < 0 ? 0 : value;
    }
}
