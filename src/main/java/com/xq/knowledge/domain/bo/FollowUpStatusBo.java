package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record FollowUpStatusBo(
        /**
         * 处理状态：0 未解决，1 已解决
         */
        @NotBlank(message = "请选择状态")
        @Pattern(regexp = "[01]", message = "状态无效")
        String status
) {
}
