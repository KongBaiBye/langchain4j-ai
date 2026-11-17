package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.common.TokenEstimate;
import com.xq.knowledge.domain.ChatMemory;
import com.xq.knowledge.domain.ChatSession;
import com.xq.knowledge.domain.ChatTokenUsage;
import com.xq.knowledge.domain.KbChunk;
import com.xq.knowledge.domain.KbDocument;
import com.xq.knowledge.domain.SysOss;
import com.xq.knowledge.domain.SysUser;
import com.xq.knowledge.domain.vo.ConsoleDayVo;
import com.xq.knowledge.domain.vo.ConsoleOverviewVo;
import com.xq.knowledge.mapper.ChatMemoryMapper;
import com.xq.knowledge.mapper.ChatSessionMapper;
import com.xq.knowledge.mapper.ChatTokenUsageMapper;
import com.xq.knowledge.mapper.KbChunkMapper;
import com.xq.knowledge.mapper.KbDocumentMapper;
import com.xq.knowledge.mapper.SysOssMapper;
import com.xq.knowledge.mapper.SysUserMapper;
import com.xq.knowledge.repository.RedisChatMemoryStore;
import com.xq.knowledge.service.ChatTokenUsageService;
import com.xq.knowledge.service.ConsoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConsoleServiceImpl implements ConsoleService {

    private final KbChunkMapper chunkMapper;
    private final KbDocumentMapper documentMapper;
    private final ChatSessionMapper sessionMapper;
    private final ChatMemoryMapper chatMemoryMapper;
    private final ChatTokenUsageMapper usageMapper;
    private final SysOssMapper ossMapper;
    private final SysUserMapper userMapper;
    private final RedisChatMemoryStore chatMemoryStore;
    private final ChatTokenUsageService chatTokenUsageService;

    /** 汇总知识库、会话和从现在起记下的 token */
    @Override
    public ConsoleOverviewVo overview() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        return new ConsoleOverviewVo(
                now,
                count(chunkMapper.selectCount(Wrappers.<KbChunk>lambdaQuery())),
                count(sessionMapper.selectCount(Wrappers.<ChatSession>lambdaQuery()
                        .ge(ChatSession::getUpdateTime, today.atStartOfDay()))),
                chatTokenUsageService.total(),
                count(documentMapper.selectCount(Wrappers.<KbDocument>lambdaQuery())),
                count(ossMapper.selectCount(Wrappers.<SysOss>lambdaQuery())),
                fileBytes(),
                count(userMapper.selectCount(Wrappers.<SysUser>lambdaQuery())),
                count(sessionMapper.selectCount(Wrappers.<ChatSession>lambdaQuery())),
                savedQuestions(),
                recentDays(today)
        );
    }

    /** 最近 7 天的会话往来和 token，没有记录的日期补 0 */
    private List<ConsoleDayVo> recentDays(LocalDate today) {
        LocalDateTime start = today.minusDays(6).atStartOfDay();
        Map<LocalDate, Long> sessions = sessionsByDay(start);
        Map<LocalDate, Long> tokens = tokensByDay(start);
        List<ConsoleDayVo> days = new ArrayList<>(7);
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            days.add(new ConsoleDayVo(
                    day,
                    sessions.getOrDefault(day, 0L),
                    tokens.getOrDefault(day, 0L)
            ));
        }
        return days;
    }

    /** 按最后往来的日期统计会话 */
    private Map<LocalDate, Long> sessionsByDay(LocalDateTime start) {
        Map<LocalDate, Long> counts = new HashMap<>();
        for (ChatSession session : sessionMapper.selectList(Wrappers.<ChatSession>lambdaQuery()
                .select(ChatSession::getUpdateTime)
                .ge(ChatSession::getUpdateTime, start))) {
            if (session.getUpdateTime() == null) {
                continue;
            }
            counts.merge(session.getUpdateTime().toLocalDate(), 1L, Long::sum);
        }
        return counts;
    }

    /** 按记录日期合计提问消耗的 token */
    private Map<LocalDate, Long> tokensByDay(LocalDateTime start) {
        Map<LocalDate, Long> counts = new HashMap<>();
        for (ChatTokenUsage usage : usageMapper.selectList(Wrappers.<ChatTokenUsage>lambdaQuery()
                .select(ChatTokenUsage::getCreateTime, ChatTokenUsage::getTotalTokens)
                .ge(ChatTokenUsage::getCreateTime, start))) {
            if (usage.getCreateTime() == null) {
                continue;
            }
            long tokens = usage.getTotalTokens() == null ? 0L : usage.getTotalTokens();
            counts.merge(usage.getCreateTime().toLocalDate(), tokens, Long::sum);
        }
        return counts;
    }

    /** 数据库里的对话加上 Redis 中更新的副本，只数提问条数 */
    private long savedQuestions() {
        Map<String, String> transcripts = new LinkedHashMap<>();
        for (ChatMemory memory : chatMemoryMapper.selectList(Wrappers.<ChatMemory>lambdaQuery()
                .select(ChatMemory::getMemoryId, ChatMemory::getMessagesJson))) {
            if (memory.getMemoryId() != null && memory.getMessagesJson() != null) {
                transcripts.put(memory.getMemoryId(), memory.getMessagesJson());
            }
        }
        try {
            transcripts.putAll(chatMemoryStore.liveTranscripts());
        } catch (RuntimeException exception) {
            log.warn("读取 Redis 中的对话失败，控制台只统计已经落库的内容: {}", exception.getMessage());
        }
        long questions = 0;
        for (String json : transcripts.values()) {
            questions += TokenEstimate.ofJson(json).questions();
        }
        return questions;
    }

    /** 文件体积合计，没有文件时是 0 */
    private long fileBytes() {
        List<Object> rows = ossMapper.selectObjs(Wrappers.<SysOss>query().select("ifnull(sum(file_size), 0)"));
        if (rows == null || rows.isEmpty() || rows.get(0) == null) {
            return 0;
        }
        return ((Number) rows.get(0)).longValue();
    }

    private static long count(Long value) {
        return value == null ? 0 : value;
    }
}
