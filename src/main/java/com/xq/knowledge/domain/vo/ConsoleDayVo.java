package com.xq.knowledge.domain.vo;

import java.time.LocalDate;

/** 控制台某一天的会话数和 token */
public record ConsoleDayVo(
        /**
         * 日期
         */
        LocalDate day,
        /**
         * 当天有过往来的会话数
         */
        long sessions,
        /**
         * 当天提问实际消耗的 token
         */
        long tokens,
        /**
         * 当天输入 token
         */
        long inputTokens,
        /**
         * 当天输出 token
         */
        long outputTokens,
        /**
         * 当天输入里命中缓存的 token
         */
        long cacheHitTokens,
        /**
         * 当天登记的待人工解答数
         */
        long followUps
) {
}
