package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

/** 参数配置视图 */
public record ConfigVo(
        Long configId,
        String configName,
        String configKey,
        String configValue,
        String configType,
        Integer configSort,
        String remark,
        LocalDateTime createTime) {}
