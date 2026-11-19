package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.common.TokenEstimate;
import com.xq.knowledge.domain.ChatFollowUp;
import com.xq.knowledge.domain.ChatMemory;
import com.xq.knowledge.domain.ChatSession;
import com.xq.knowledge.domain.ChatTokenUsage;
import com.xq.knowledge.domain.KbChunk;
import com.xq.knowledge.domain.KbDocument;
import com.xq.knowledge.domain.SysOss;
import com.xq.knowledge.domain.SysUser;
import com.xq.knowledge.domain.vo.ConsoleDayVo;
import com.xq.knowledge.domain.vo.ConsoleDocumentVo;
import com.xq.knowledge.domain.vo.ConsoleOverviewVo;
import com.xq.knowledge.domain.vo.ConsoleTypeVo;
import com.xq.knowledge.mapper.ChatFollowUpMapper;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 控制台概览数据。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConsoleServiceImpl implements ConsoleService {

    private final KbChunkMapper chunkMapper;
    private final KbDocumentMapper documentMapper;
    private final ChatSessionMapper sessionMapper;
    private final ChatMemoryMapper chatMemoryMapper;
    private final ChatTokenUsageMapper usageMapper;
    private final ChatFollowUpMapper followUpMapper;
    private final SysOssMapper ossMapper;
    private final SysUserMapper userMapper;
    private final RedisChatMemoryStore chatMemoryStore;
    private final ChatTokenUsageService chatTokenUsageService;

    /** 汇总知识库、会话和从现在起记下的 token */
    @Override
    public ConsoleOverviewVo overview() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        List<KbDocument> documents = documentMapper.selectList(Wrappers.<KbDocument>lambdaQuery()
                .select(KbDocument::getOriginalName, KbDocument::getFileSuffix,
                        KbDocument::getFileSize, KbDocument::getChunkCount));
        TokenParts tokens = tokenParts();
        return new ConsoleOverviewVo(
                now,
                count(chunkMapper.selectCount(Wrappers.<KbChunk>lambdaQuery())),
                count(sessionMapper.selectCount(Wrappers.<ChatSession>lambdaQuery()
                        .ge(ChatSession::getUpdateTime, today.atStartOfDay()))),
                chatTokenUsageService.total(),
                documents.size(),
                count(ossMapper.selectCount(Wrappers.<SysOss>lambdaQuery())),
                fileBytes(),
                count(userMapper.selectCount(Wrappers.<SysUser>lambdaQuery())),
                count(sessionMapper.selectCount(Wrappers.<ChatSession>lambdaQuery())),
                savedQuestions(),
                count(followUpMapper.selectCount(Wrappers.<ChatFollowUp>lambdaQuery()
                        .eq(ChatFollowUp::getStatus, "0"))),
                count(followUpMapper.selectCount(Wrappers.<ChatFollowUp>lambdaQuery()
                        .eq(ChatFollowUp::getStatus, "0")
                        .ge(ChatFollowUp::getCreateTime, today.atStartOfDay()))),
                tokens.input(),
                tokens.output(),
                tokens.cacheHit(),
                tokens.todayTotal(),
                tokens.todayInput(),
                tokens.todayOutput(),
                tokens.todayCacheHit(),
                tokens.weekTotal(),
                tokens.weekInput(),
                tokens.weekOutput(),
                tokens.weekCacheHit(),
                tokens.monthTotal(),
                tokens.monthInput(),
                tokens.monthOutput(),
                tokens.monthCacheHit(),
                recentDays(today),
                documentTypes(documents),
                documentRanking(documents)
        );
    }

    /** 最近 7 天的会话往来和 token，没有记录的日期补 0 */
    private List<ConsoleDayVo> recentDays(LocalDate today) {
        LocalDateTime start = today.minusDays(6).atStartOfDay();
        Map<LocalDate, Long> sessions = sessionsByDay(start);
        Map<LocalDate, long[]> tokens = tokensByDay(start);
        Map<LocalDate, Long> followUps = followUpsByDay(start);
        List<ConsoleDayVo> days = new ArrayList<>(7);
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            long[] tokenParts = tokens.getOrDefault(day, new long[4]);
            days.add(new ConsoleDayVo(
                    day,
                    sessions.getOrDefault(day, 0L),
                    tokenParts[0],
                    tokenParts[1],
                    tokenParts[2],
                    tokenParts[3],
                    followUps.getOrDefault(day, 0L)
            ));
        }
        return days;
    }

    /** 按登记日期统计待人工解答 */
    private Map<LocalDate, Long> followUpsByDay(LocalDateTime start) {
        Map<LocalDate, Long> counts = new HashMap<>();
        for (ChatFollowUp followUp : followUpMapper.selectList(Wrappers.<ChatFollowUp>lambdaQuery()
                .select(ChatFollowUp::getCreateTime)
                .eq(ChatFollowUp::getStatus, "0")
                .ge(ChatFollowUp::getCreateTime, start))) {
            if (followUp.getCreateTime() == null) {
                continue;
            }
            counts.merge(followUp.getCreateTime().toLocalDate(), 1L, Long::sum);
        }
        return counts;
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

    /** 按记录日期合计提问消耗的 token，数组依次为总量、输入、输出和缓存命中。 */
    private Map<LocalDate, long[]> tokensByDay(LocalDateTime start) {
        Map<LocalDate, long[]> counts = new HashMap<>();
        for (ChatTokenUsage usage : usageMapper.selectList(Wrappers.<ChatTokenUsage>lambdaQuery()
                .select(ChatTokenUsage::getCreateTime, ChatTokenUsage::getTotalTokens,
                        ChatTokenUsage::getInputTokens, ChatTokenUsage::getOutputTokens,
                        ChatTokenUsage::getCacheHitTokens)
                .ge(ChatTokenUsage::getCreateTime, start))) {
            if (usage.getCreateTime() == null) {
                continue;
            }
            long[] parts = counts.computeIfAbsent(usage.getCreateTime().toLocalDate(), key -> new long[4]);
            parts[0] += number(usage.getTotalTokens());
            parts[1] += number(usage.getInputTokens());
            parts[2] += number(usage.getOutputTokens());
            parts[3] += number(usage.getCacheHitTokens());
        }
        return counts;
    }

    /** 输入、输出、缓存命中，以及今日、本周、本月的同样拆分。 */
    private TokenParts tokenParts() {
        LocalDate today = LocalDate.now();
        LocalDateTime weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime dayStart = today.atStartOfDay();
        String dayStartSql = sqlTime(dayStart);
        String weekStartSql = sqlTime(weekStart);
        String monthStartSql = sqlTime(monthStart);
        List<Map<String, Object>> rows = usageMapper.selectMaps(Wrappers.<ChatTokenUsage>query()
                .select("ifnull(sum(input_tokens), 0) as input_tokens",
                        "ifnull(sum(output_tokens), 0) as output_tokens",
                        "ifnull(sum(cache_hit_tokens), 0) as cache_hit_tokens",
                        periodSum("total_tokens", dayStartSql, "today_tokens"),
                        periodSum("input_tokens", dayStartSql, "today_input_tokens"),
                        periodSum("output_tokens", dayStartSql, "today_output_tokens"),
                        periodSum("cache_hit_tokens", dayStartSql, "today_cache_hit_tokens"),
                        periodSum("total_tokens", weekStartSql, "week_tokens"),
                        periodSum("input_tokens", weekStartSql, "week_input_tokens"),
                        periodSum("output_tokens", weekStartSql, "week_output_tokens"),
                        periodSum("cache_hit_tokens", weekStartSql, "week_cache_hit_tokens"),
                        periodSum("total_tokens", monthStartSql, "month_tokens"),
                        periodSum("input_tokens", monthStartSql, "month_input_tokens"),
                        periodSum("output_tokens", monthStartSql, "month_output_tokens"),
                        periodSum("cache_hit_tokens", monthStartSql, "month_cache_hit_tokens")));
        if (rows.isEmpty() || rows.get(0) == null) {
            return new TokenParts(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        Map<String, Object> row = rows.get(0);
        return new TokenParts(
                column(row, "input_tokens"),
                column(row, "output_tokens"),
                column(row, "cache_hit_tokens"),
                column(row, "today_tokens"),
                column(row, "today_input_tokens"),
                column(row, "today_output_tokens"),
                column(row, "today_cache_hit_tokens"),
                column(row, "week_tokens"),
                column(row, "week_input_tokens"),
                column(row, "week_output_tokens"),
                column(row, "week_cache_hit_tokens"),
                column(row, "month_tokens"),
                column(row, "month_input_tokens"),
                column(row, "month_output_tokens"),
                column(row, "month_cache_hit_tokens")
        );
    }

    /** 某一天及之后的 token 列合计。 */
    private static String periodSum(String column, String start, String alias) {
        return "ifnull(sum(case when create_time >= '" + start + "' then " + column + " else 0 end), 0) as " + alias;
    }

    /** 按列名读取合计值，忽略大小写 */
    private static long column(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value == null) {
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                    value = entry.getValue();
                    break;
                }
            }
        }
        return number(value);
    }

    /** 全量与分时段的 token 拆分 */
    private record TokenParts(
            long input,
            long output,
            long cacheHit,
            long todayTotal,
            long todayInput,
            long todayOutput,
            long todayCacheHit,
            long weekTotal,
            long weekInput,
            long weekOutput,
            long weekCacheHit,
            long monthTotal,
            long monthInput,
            long monthOutput,
            long monthCacheHit
    ) {
    }

    /** MySQL 兼容的 datetime 条件值。 */
    private static String sqlTime(LocalDateTime value) {
        return value.toString().replace('T', ' ');
    }

    /** 按文件后缀汇总当前知识库文档。 */
    private List<ConsoleTypeVo> documentTypes(List<KbDocument> documents) {
        Map<String, Long> counts = new HashMap<>();
        for (KbDocument document : documents) {
            counts.merge(documentType(document), 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(entry -> new ConsoleTypeVo(entry.getKey(), entry.getValue()))
                .toList();
    }

    /** 切片量最多的 6 篇当前文档，用于横向对比。 */
    private List<ConsoleDocumentVo> documentRanking(List<KbDocument> documents) {
        return documents.stream()
                .sorted(Comparator.comparingLong(ConsoleServiceImpl::chunkCount).reversed()
                        .thenComparing(document -> document.getOriginalName() == null ? "" : document.getOriginalName()))
                .limit(6)
                .map(document -> new ConsoleDocumentVo(
                        document.getOriginalName() == null || document.getOriginalName().isBlank()
                                ? "未命名文档" : document.getOriginalName(),
                        documentType(document),
                        number(document.getFileSize()),
                        chunkCount(document)))
                .toList();
    }

    /** 用文件后缀作为文档类型展示名 */
    private static String documentType(KbDocument document) {
        String suffix = document.getFileSuffix();
        if (suffix == null || suffix.isBlank()) {
            return "未标注";
        }
        String normalized = suffix.trim();
        return normalized.startsWith(".") ? normalized.substring(1).toUpperCase(Locale.ROOT)
                : normalized.toUpperCase(Locale.ROOT);
    }

    /** 切片数为空时按 0 */
    private static long chunkCount(KbDocument document) {
        return document.getChunkCount() == null ? 0L : Math.max(document.getChunkCount(), 0);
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

    /** 非数字按 0 */
    private static long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    /** 空计数按 0 */
    private static long count(Long value) {
        return value == null ? 0 : value;
    }
}
