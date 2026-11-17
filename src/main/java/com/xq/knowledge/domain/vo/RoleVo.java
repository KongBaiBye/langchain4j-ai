package com.xq.knowledge.domain.vo;

import java.util.List;

public record RoleVo(
        Long roleId,
        String roleName,
        String roleKey,
        Integer roleSort,
        String status,
        String remark,
        List<Long> menuIds
) {
}
