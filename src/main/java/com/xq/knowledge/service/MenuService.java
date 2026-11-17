package com.xq.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.auth.LoginUser;
import com.xq.knowledge.domain.bo.MenuSaveBo;
import com.xq.knowledge.domain.entity.SysMenu;
import com.xq.knowledge.domain.vo.MenuVo;
import com.xq.knowledge.mapper.SysMenuMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class MenuService {

    private final SysMenuMapper menuMapper;
    private final JdbcTemplate jdbc;

    public MenuService(SysMenuMapper menuMapper, JdbcTemplate jdbc) {
        this.menuMapper = menuMapper;
        this.jdbc = jdbc;
    }

    public List<MenuVo> tree() {
        return toTree(menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getOrderNum)
                .orderByAsc(SysMenu::getMenuId)));
    }

    public List<MenuVo> sidebar(LoginUser user) {
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .eq(SysMenu::getStatus, "0")
                .in(SysMenu::getMenuType, List.of("M", "C"))
                .orderByAsc(SysMenu::getOrderNum)
                .orderByAsc(SysMenu::getMenuId));
        if (!user.roles().contains("admin")) {
            Set<Long> granted = new LinkedHashSet<>(expand(grantedIds(user.userId())));
            menus = menus.stream()
                    .filter(menu -> granted.contains(menu.getMenuId()))
                    .toList();
        }
        menus = menus.stream().filter(menu -> "0".equals(menu.getVisible())).toList();
        return toTree(menus);
    }

    public List<Long> expand(List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return List.of();
        }
        Map<Long, SysMenu> byId = new HashMap<>();
        for (SysMenu menu : menuMapper.selectList(null)) {
            byId.put(menu.getMenuId(), menu);
        }
        Set<Long> keep = new LinkedHashSet<>();
        for (Long menuId : menuIds) {
            if (byId.containsKey(menuId)) {
                keep.add(menuId);
            }
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Long menuId : new ArrayList<>(keep)) {
                Long parentId = byId.get(menuId).getParentId();
                if (parentId != null && parentId != 0 && keep.add(parentId)) {
                    changed = true;
                }
            }
        }
        return new ArrayList<>(keep);
    }

    @Transactional
    public void create(MenuSaveBo request) {
        SysMenu menu = new SysMenu();
        fill(menu, request);
        menuMapper.insert(menu);
    }

    @Transactional
    public void update(Long menuId, MenuSaveBo request) {
        SysMenu menu = required(menuId);
        fill(menu, request);
        menuMapper.updateById(menu);
    }

    @Transactional
    public void delete(Long menuId) {
        required(menuId);
        Long children = menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery().eq(SysMenu::getParentId, menuId));
        if (children != null && children > 0) {
            throw new IllegalArgumentException("请先删除子菜单");
        }
        jdbc.update("delete from sys_role_menu where menu_id = ?", menuId);
        menuMapper.deleteById(menuId);
    }

    private List<Long> grantedIds(Long userId) {
        return jdbc.query("""
                select distinct rm.menu_id
                from sys_role_menu rm
                join sys_user_role ur on ur.role_id = rm.role_id
                join sys_role r on r.role_id = ur.role_id
                where ur.user_id = ? and r.status = '0'
                """, (rs, row) -> rs.getLong(1), userId);
    }

    private void fill(SysMenu menu, MenuSaveBo request) {
        String menuType = request.menuType().trim();
        String path = blankToEmpty(request.path());
        String component = blankToNull(request.component());
        String perms = blankToNull(request.perms());
        assertType(menuType);
        assertFlag(request.visible(), "显示状态不正确");
        assertFlag(request.status(), "菜单状态不正确");
        assertParent(menu.getMenuId(), request.parentId(), menuType);
        if (!"F".equals(menuType) && path.isBlank()) {
            throw new IllegalArgumentException("请填写路由地址");
        }
        if ("C".equals(menuType) && component == null) {
            throw new IllegalArgumentException("请填写组件路径");
        }
        if ("F".equals(menuType) && perms == null) {
            throw new IllegalArgumentException("请填写权限标识");
        }
        if ("C".equals(menuType)) {
            Long duplicated = menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery()
                    .eq(SysMenu::getMenuType, "C")
                    .eq(SysMenu::getPath, path)
                    .ne(menu.getMenuId() != null, SysMenu::getMenuId, menu.getMenuId()));
            if (duplicated != null && duplicated > 0) {
                throw new IllegalArgumentException("路由地址已存在");
            }
        }
        menu.setMenuName(request.menuName().trim());
        menu.setParentId(request.parentId());
        menu.setOrderNum(request.orderNum());
        menu.setPath("F".equals(menuType) ? "" : path);
        menu.setComponent("C".equals(menuType) ? component : "");
        menu.setMenuType(menuType);
        menu.setVisible(request.visible());
        menu.setStatus(request.status());
        menu.setPerms(perms == null ? "" : perms);
    }

    private void assertParent(Long menuId, Long parentId, String menuType) {
        if (parentId == 0) {
            if ("F".equals(menuType)) {
                throw new IllegalArgumentException("按钮必须挂在菜单下");
            }
            return;
        }
        if (menuId != null && menuId.equals(parentId)) {
            throw new IllegalArgumentException("上级菜单不能是自己");
        }
        SysMenu parent = menuMapper.selectById(parentId);
        if (parent == null) {
            throw new IllegalArgumentException("上级菜单不存在");
        }
        if ("F".equals(parent.getMenuType())) {
            throw new IllegalArgumentException("按钮下不能再挂菜单");
        }
        if ("F".equals(menuType) && !"C".equals(parent.getMenuType())) {
            throw new IllegalArgumentException("按钮必须挂在菜单下");
        }
        Long current = parentId;
        while (current != null && current != 0) {
            if (menuId != null && menuId.equals(current)) {
                throw new IllegalArgumentException("上级菜单不能是自己的子菜单");
            }
            SysMenu cursor = menuMapper.selectById(current);
            if (cursor == null) {
                break;
            }
            current = cursor.getParentId();
        }
    }

    private SysMenu required(Long menuId) {
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            throw new IllegalArgumentException("菜单不存在");
        }
        return menu;
    }

    private List<MenuVo> toTree(List<SysMenu> menus) {
        Map<Long, MenuVo> byId = new HashMap<>();
        for (SysMenu menu : menus) {
            byId.put(menu.getMenuId(), toVo(menu));
        }
        List<MenuVo> roots = new ArrayList<>();
        for (MenuVo menu : byId.values()) {
            MenuVo parent = menu.parentId() == null ? null : byId.get(menu.parentId());
            if (parent == null) {
                roots.add(menu);
            } else {
                parent.children().add(menu);
            }
        }
        sort(roots);
        return roots;
    }

    private void sort(List<MenuVo> menus) {
        menus.sort(Comparator.comparing(MenuVo::orderNum, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(MenuVo::menuId));
        for (MenuVo menu : menus) {
            sort(menu.children());
        }
    }

    private MenuVo toVo(SysMenu menu) {
        return new MenuVo(
                menu.getMenuId(),
                menu.getMenuName(),
                menu.getParentId(),
                menu.getOrderNum(),
                menu.getPath(),
                menu.getComponent(),
                menu.getMenuType(),
                menu.getVisible(),
                menu.getStatus(),
                menu.getPerms(),
                new ArrayList<>());
    }

    private void assertType(String menuType) {
        if (!"M".equals(menuType) && !"C".equals(menuType) && !"F".equals(menuType)) {
            throw new IllegalArgumentException("菜单类型不正确");
        }
    }

    private void assertFlag(String value, String message) {
        if (!"0".equals(value) && !"1".equals(value)) {
            throw new IllegalArgumentException(message);
        }
    }

    private String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
