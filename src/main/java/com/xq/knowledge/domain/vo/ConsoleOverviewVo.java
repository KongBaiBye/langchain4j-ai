package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;
import java.util.List;

/** 控制台概览数据 */
public record ConsoleOverviewVo(
        /**
         * 服务器当前时间
         */
        LocalDateTime serverTime,
        /**
         * 知识库切片数
         */
        long chunkCount,
        /**
         * 今天有过往来的会话数
         */
        long todaySessionCount,
        /**
         * 之后每次提问累计的实际 token
         */
        long tokenCount,
        /**
         * 知识库文档数
         */
        long documentCount,
        /**
         * 对象存储文件数
         */
        long fileCount,
        /**
         * 对象存储占用字节
         */
        long fileBytes,
        /**
         * 用户数
         */
        long userCount,
        /**
         * 累计会话数
         */
        long sessionCount,
        /**
         * 已保存的提问条数
         */
        long questionCount,
        /**
         * 待人工解答登记总数
         */
        long followUpCount,
        /**
         * 今日待人工解答登记数
         */
        long todayFollowUpCount,
        /**
         * 全部已记录的输入 token
         */
        long inputTokenCount,
        /**
         * 全部已记录的输出 token
         */
        long outputTokenCount,
        /**
         * 全部已记录的缓存命中 token，包含在输入里
         */
        long cacheHitTokenCount,
        /**
         * 今日已记录 token
         */
        long todayTokenCount,
        /**
         * 今日输入 token
         */
        long todayInputTokenCount,
        /**
         * 今日输出 token
         */
        long todayOutputTokenCount,
        /**
         * 今日缓存命中 token
         */
        long todayCacheHitTokenCount,
        /**
         * 本周（周一至今）已记录 token
         */
        long weekTokenCount,
        /**
         * 本周输入 token
         */
        long weekInputTokenCount,
        /**
         * 本周输出 token
         */
        long weekOutputTokenCount,
        /**
         * 本周缓存命中 token
         */
        long weekCacheHitTokenCount,
        /**
         * 本月（1 日至今）已记录 token
         */
        long monthTokenCount,
        /**
         * 本月输入 token
         */
        long monthInputTokenCount,
        /**
         * 本月输出 token
         */
        long monthOutputTokenCount,
        /**
         * 本月缓存命中 token
         */
        long monthCacheHitTokenCount,
        /**
         * 最近 7 天，含今天，从早到晚
         */
        List<ConsoleDayVo> recentDays,
        /**
         * 当前知识库文档类型分布
         */
        List<ConsoleTypeVo> documentTypes,
        /**
         * 当前知识库中切片量最多的文档，最多 6 条
         */
        List<ConsoleDocumentVo> documents
) {
}
