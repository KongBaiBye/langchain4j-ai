package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

/** 字典类型视图 */
public record DictTypeVo(
        Long dictId,
        String dictName,
        String dictType,
        String status,
        String remark,
        LocalDateTime createTime
) {
}
