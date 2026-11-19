package com.xq.knowledge.domain.vo;

import java.util.List;

/** 角色详情视图 */
public record RoleVo(
        /**
         * 角色主键
         */
        Long roleId,
        /**
         * 角色名称
         */
        String roleName,
        /**
         * 角色标识
         */
        String roleKey,
        /**
         * 显示顺序
         */
        Integer roleSort,
        /**
         * 状态：0 正常，1 停用
         */
        String status,
        /**
         * 备注
         */
        String remark,
        /**
         * 菜单主键
         */
        List<Long> menuIds
) {
}
