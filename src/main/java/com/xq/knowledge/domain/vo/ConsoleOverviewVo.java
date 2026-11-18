package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;
import java.util.List;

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
         * 全部已记录的输入 token
         */
        long inputTokenCount,
        /**
         * 全部已记录的输出 token
         */
        long outputTokenCount,
        /**
         * 今日已记录 token
         */
        long todayTokenCount,
        /**
         * 本周（周一至今）已记录 token
         */
        long weekTokenCount,
        /**
         * 本月（1 日至今）已记录 token
         */
        long monthTokenCount,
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
