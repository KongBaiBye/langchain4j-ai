package com.xq.knowledge.domain.vo;

/** 字典数据视图 */
public record DictDataVo(
        Long dictCode,
        Integer dictSort,
        String dictLabel,
        String dictValue,
        String dictType,
        String status,
        String remark
) {
}
