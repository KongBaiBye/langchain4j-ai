package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.MenuService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.auth.LoginUser;
import com.xq.knowledge.domain.bo.MenuSaveBo;
import com.xq.knowledge.domain.SysMenu;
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
public class MenuServiceImpl implements MenuService {

    private final SysMenuMapper menuMapper;
    private final JdbcTemplate jdbc;

    public MenuServiceImpl(SysMenuMapper menuMapper, JdbcTemplate jdbc) {
        this.menuMapper = menuMapper;
        this.jdbc = jdbc;
    }

    /** 查询全部菜单树 */
    public List<MenuVo> tree() {
        return toTree(menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getOrderNum)
                .orderByAsc(SysMenu::getMenuId)));
    }

    /** 查询当前用户侧边栏可见菜单 */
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

    /** 补齐菜单的上级节点 */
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

    /** 新增菜单 */
    @Transactional
    public void create(MenuSaveBo request) {
        SysMenu menu = new SysMenu();
        fill(menu, request);
        menuMapper.insert(menu);
    }

    /** 修改菜单 */
    @Transactional
    public void update(Long menuId, MenuSaveBo request) {
        SysMenu menu = required(menuId);
        fill(menu, request);
        menuMapper.updateById(menu);
    }

    /** 删除没有子节点的菜单 */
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

    /** 查询用户通过角色获得的菜单 */
    private List<Long> grantedIds(Long userId) {
        return jdbc.query("""
                select distinct rm.menu_id
                from sys_role_menu rm
                join sys_user_role ur on ur.role_id = rm.role_id
                join sys_role r on r.role_id = ur.role_id
                where ur.user_id = ? and r.status = '0'
                """, (rs, row) -> rs.getLong(1), userId);
    }

    /** 按菜单类型校验并写入字段 */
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

    /** 校验上级菜单存在，且不会形成循环 */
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

    /** 按主键读取菜单 */
    private SysMenu required(Long menuId) {
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            throw new IllegalArgumentException("菜单不存在");
        }
        return menu;
    }

    /** 把菜单列表组装成树 */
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

    /** 按显示顺序和主键排序 */
    private void sort(List<MenuVo> menus) {
        menus.sort(Comparator.comparing(MenuVo::orderNum, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(MenuVo::menuId));
        for (MenuVo menu : menus) {
            sort(menu.children());
        }
    }

    /** 转成菜单树节点 */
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

    /** 校验菜单类型 */
    private void assertType(String menuType) {
        if (!"M".equals(menuType) && !"C".equals(menuType) && !"F".equals(menuType)) {
            throw new IllegalArgumentException("菜单类型不正确");
        }
    }

    /** 校验显示或状态标记 */
    private void assertFlag(String value, String message) {
        if (!"0".equals(value) && !"1".equals(value)) {
            throw new IllegalArgumentException(message);
        }
    }

    /** 空白转成空字符串 */
    private String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    /** 空白转成空 */
    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
