package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

/** 聊天会话视图 */
public record ChatSessionVo(
        /**
         * 会话编号
         */
        String memoryId,
        /**
         * 会话标题
         */
        String title,
        /**
         * 最后活动时间
         */
        LocalDateTime updateTime
) {
}
