package com.xq.knowledge.domain.vo;

import java.util.List;

public record MenuVo(
        Long menuId,
        String menuName,
        Long parentId,
        Integer orderNum,
        String path,
        String component,
        String menuType,
        String visible,
        String status,
        String perms,
        List<MenuVo> children
) {
}
