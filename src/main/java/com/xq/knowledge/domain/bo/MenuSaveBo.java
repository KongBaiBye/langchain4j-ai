package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MenuSaveBo(
        @NotBlank(message = "请填写菜单名称") @Size(max = 50, message = "菜单名称不能超过 50 个字符") String menuName,
        @NotNull(message = "请选择上级菜单") Long parentId,
        @NotNull(message = "请填写排序") Integer orderNum,
        @Size(max = 200, message = "路由地址不能超过 200 个字符") String path,
        @Size(max = 255, message = "组件路径不能超过 255 个字符") String component,
        @NotBlank(message = "请选择菜单类型") String menuType,
        @NotBlank(message = "请选择显示状态") String visible,
        @NotBlank(message = "请选择菜单状态") String status,
        @Size(max = 100, message = "权限标识不能超过 100 个字符") String perms
) {
}
