package com.xq.knowledge.domain.vo;

/** 一轮对话发言视图 */
public record ChatTurnVo(
        /**
         * 发言角色：user 或 assistant
         */
        String role,
        /**
         * 发言内容
         */
        String text
) {
}
