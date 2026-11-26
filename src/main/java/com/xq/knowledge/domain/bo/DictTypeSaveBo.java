package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;

/** 字典类型保存入参 */
public record DictTypeSaveBo(
        @NotBlank(message = "请填写字典名称")
        String dictName,
        @NotBlank(message = "请填写字典类型")
        String dictType,
        @NotBlank(message = "请选择状态")
        String status,
        String remark
) {
}
