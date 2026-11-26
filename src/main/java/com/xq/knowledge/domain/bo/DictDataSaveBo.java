package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 字典数据保存入参 */
public record DictDataSaveBo(
        @NotNull(message = "请填写排序")
        Integer dictSort,
        @NotBlank(message = "请填写字典标签")
        String dictLabel,
        @NotBlank(message = "请填写字典键值")
        String dictValue,
        @NotBlank(message = "请填写字典类型")
        String dictType,
        @NotBlank(message = "请选择状态")
        String status,
        String remark
) {
}
