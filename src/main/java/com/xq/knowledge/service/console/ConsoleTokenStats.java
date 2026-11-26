package com.xq.knowledge.service.console;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.ChatTokenUsage;
import com.xq.knowledge.domain.vo.ConsoleDayVo;
import com.xq.knowledge.mapper.ChatFollowUpMapper;
import com.xq.knowledge.mapper.ChatSessionMapper;
import com.xq.knowledge.mapper.ChatTokenUsageMapper;
import com.xq.knowledge.domain.ChatFollowUp;
import com.xq.knowledge.domain.ChatSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 控制台 token 与按日趋势。 */
@Component
@RequiredArgsConstructor
public class ConsoleTokenStats {

    private final ChatTokenUsageMapper usageMapper;
    private final ChatSessionMapper sessionMapper;
    private final ChatFollowUpMapper followUpMapper;

    /** 输入、输出、缓存命中，以及今日、本周、本月的同样拆分 */
    public Parts parts() {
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
            return Parts.EMPTY;
        }
        Map<String, Object> row = rows.get(0);
        return new Parts(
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

    /** 最近 7 天的会话往来和 token */
    public List<ConsoleDayVo> recentDays(LocalDate today) {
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

    private static String periodSum(String column, String start, String alias) {
        return "ifnull(sum(case when create_time >= '" + start + "' then " + column + " else 0 end), 0) as " + alias;
    }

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

    private static String sqlTime(LocalDateTime value) {
        return value.toString().replace('T', ' ');
    }

    private static long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    /** 全量与分时段的 token 拆分 */
    public record Parts(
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
        static final Parts EMPTY = new Parts(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }
}
