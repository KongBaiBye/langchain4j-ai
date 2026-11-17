package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RoleSaveBo(
        @NotBlank(message = "请填写角色名称") @Size(max = 30, message = "角色名称不能超过 30 个字符") String roleName,
        @NotBlank(message = "请填写角色标识") @Size(max = 100, message = "角色标识不能超过 100 个字符") String roleKey,
        @NotNull(message = "请填写排序") Integer roleSort,
        @NotBlank(message = "请选择状态") String status,
        @Size(max = 500, message = "备注不能超过 500 个字符") String remark,
        List<Long> menuIds
) {
}
