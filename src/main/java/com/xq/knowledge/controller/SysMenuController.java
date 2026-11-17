package com.xq.knowledge.controller;

import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.auth.ForbiddenException;
import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.domain.bo.MenuSaveBo;
import com.xq.knowledge.domain.vo.MenuVo;
import com.xq.knowledge.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/system/menus")
public class SysMenuController {

    private final MenuService menuService;

    public SysMenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /** 菜单树 */
    @GetMapping
    public ApiResponse<List<MenuVo>> list() {
        if (!AuthContext.has("system:menu:list") && !AuthContext.has("system:role:list")) {
            throw new ForbiddenException("没有权限");
        }
        return ApiResponse.ok(menuService.tree());
    }

    /** 新增菜单 */
    @PostMapping
    @RequiresPerm("system:menu:add")
    public ApiResponse<Void> create(@Valid @RequestBody MenuSaveBo request) {
        menuService.create(request);
        return ApiResponse.ok(null);
    }

    /** 修改菜单 */
    @PutMapping("/{menuId}")
    @RequiresPerm("system:menu:edit")
    public ApiResponse<Void> update(@PathVariable Long menuId, @Valid @RequestBody MenuSaveBo request) {
        menuService.update(menuId, request);
        return ApiResponse.ok(null);
    }

    /** 删除菜单 */
    @DeleteMapping("/{menuId}")
    @RequiresPerm("system:menu:remove")
    public ApiResponse<Void> delete(@PathVariable Long menuId) {
        menuService.delete(menuId);
        return ApiResponse.ok(null);
    }
}
