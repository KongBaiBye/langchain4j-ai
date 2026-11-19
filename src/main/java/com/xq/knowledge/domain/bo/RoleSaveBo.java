package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 角色保存入参 */
public record RoleSaveBo(
        /**
         * 角色名称
         */
        @NotBlank(message = "请填写角色名称")
        @Size(max = 30, message = "角色名称不能超过 30 个字符")
        String roleName,
        /**
         * 角色标识
         */
        @NotBlank(message = "请填写角色标识")
        @Size(max = 100, message = "角色标识不能超过 100 个字符")
        String roleKey,
        /**
         * 显示顺序
         */
        @NotNull(message = "请填写排序")
        Integer roleSort,
        /**
         * 状态：0 正常，1 停用
         */
        @NotBlank(message = "请选择状态")
        String status,
        /**
         * 备注
         */
        @Size(max = 500, message = "备注不能超过 500 个字符")
        String remark,
        /**
         * 菜单主键
         */
        List<Long> menuIds
) {
}
