package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 菜单保存入参 */
public record MenuSaveBo(
        /**
         * 菜单名称
         */
        @NotBlank(message = "请填写菜单名称")
        @Size(max = 50, message = "菜单名称不能超过 50 个字符")
        String menuName,
        /**
         * 上级菜单，0 表示顶级
         */
        @NotNull(message = "请选择上级菜单")
        Long parentId,
        /**
         * 显示顺序
         */
        @NotNull(message = "请填写排序")
        Integer orderNum,
        /**
         * 路由地址
         */
        @Size(max = 200, message = "路由地址不能超过 200 个字符")
        String path,
        /**
         * 前端组件名
         */
        @Size(max = 255, message = "组件路径不能超过 255 个字符")
        String component,
        /**
         * 类型：M 目录，C 菜单，F 按钮
         */
        @NotBlank(message = "请选择菜单类型")
        String menuType,
        /**
         * 是否显示：0 显示，1 隐藏
         */
        @NotBlank(message = "请选择显示状态")
        String visible,
        /**
         * 状态：0 正常，1 停用
         */
        @NotBlank(message = "请选择菜单状态")
        String status,
        /**
         * 权限标识
         */
        @Size(max = 100, message = "权限标识不能超过 100 个字符")
        String perms
) {
}
