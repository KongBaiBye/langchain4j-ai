package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;

/** 聊天提问入参 */
public record ChatBo(
        /**
         * 用户问题
         */
        @NotBlank(message = "问题不能为空")
        String message,
        /**
         * 会话编号
         */
        @NotBlank(message = "会话不能为空")
        String memoryId
) {
}
