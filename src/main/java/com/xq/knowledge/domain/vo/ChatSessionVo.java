package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

public record ChatSessionVo(
        String memoryId,
        String title,
        LocalDateTime updateTime
) {
}
