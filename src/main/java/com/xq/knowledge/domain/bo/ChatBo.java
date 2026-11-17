package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;

public record ChatBo(
        @NotBlank(message = "问题不能为空") String message,
        @NotBlank(message = "会话不能为空") String memoryId
) {
}
