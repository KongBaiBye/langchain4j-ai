package com.xq.knowledge.domain.vo;

/** 角色下拉选项视图 */
public record RoleOptionVo(
        /**
         * 角色主键
         */
        Long roleId,
        /**
         * 角色名称
         */
        String roleName
) {
}
