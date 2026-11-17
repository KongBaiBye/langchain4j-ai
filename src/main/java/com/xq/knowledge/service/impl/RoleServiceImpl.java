package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.MenuService;
import com.xq.knowledge.service.RoleService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.bo.RoleSaveBo;
import com.xq.knowledge.domain.SysRole;
import com.xq.knowledge.domain.vo.RoleVo;
import com.xq.knowledge.mapper.SysRoleMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RoleServiceImpl implements RoleService {

    private final SysRoleMapper roleMapper;
    private final JdbcTemplate jdbc;
    private final MenuService menuService;

    public RoleServiceImpl(SysRoleMapper roleMapper, JdbcTemplate jdbc, MenuService menuService) {
        this.roleMapper = roleMapper;
        this.jdbc = jdbc;
        this.menuService = menuService;
    }

    /** 查询角色及其菜单 */
    public List<RoleVo> list() {
        List<SysRole> roles = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                .orderByAsc(SysRole::getRoleSort)
                .orderByAsc(SysRole::getRoleId));
        Map<Long, List<Long>> menuIds = new LinkedHashMap<>();
        jdbc.query("select role_id, menu_id from sys_role_menu", rs -> {
            menuIds.computeIfAbsent(rs.getLong(1), key -> new ArrayList<>()).add(rs.getLong(2));
        });
        return roles.stream()
                .map(role -> new RoleVo(
                        role.getRoleId(),
                        role.getRoleName(),
                        role.getRoleKey(),
                        role.getRoleSort(),
                        role.getStatus(),
                        role.getRemark(),
                        menuIds.getOrDefault(role.getRoleId(), List.of())))
                .toList();
    }

    /** 新增角色并分配菜单 */
    @Transactional
    public void create(RoleSaveBo request) {
        String roleKey = normalizeKey(request.roleKey());
        assertStatus(request.status());
        assertKeyAvailable(roleKey, null);
        SysRole role = new SysRole();
        role.setRoleName(request.roleName().trim());
        role.setRoleKey(roleKey);
        role.setRoleSort(request.roleSort());
        role.setStatus(request.status());
        role.setRemark(blankToEmpty(request.remark()));
        role.setCreateTime(LocalDateTime.now());
        roleMapper.insert(role);
        replaceMenus(role.getRoleId(), request.menuIds());
    }

    /** 修改角色并重新分配菜单 */
    @Transactional
    public void update(Long roleId, RoleSaveBo request) {
        SysRole role = required(roleId);
        String roleKey = normalizeKey(request.roleKey());
        assertStatus(request.status());
        if (roleId == 1 && !"admin".equals(roleKey)) {
            throw new IllegalArgumentException("不能修改管理员角色标识");
        }
        if (roleId == 1 && !"0".equals(request.status())) {
            throw new IllegalArgumentException("不能停用管理员角色");
        }
        assertKeyAvailable(roleKey, roleId);
        role.setRoleName(request.roleName().trim());
        role.setRoleKey(roleKey);
        role.setRoleSort(request.roleSort());
        role.setStatus(request.status());
        role.setRemark(blankToEmpty(request.remark()));
        role.setUpdateTime(LocalDateTime.now());
        roleMapper.updateById(role);
        replaceMenus(roleId, request.menuIds());
    }

    /** 删除未被用户使用的角色 */
    @Transactional
    public void delete(Long roleId) {
        required(roleId);
        if (roleId == 1) {
            throw new IllegalArgumentException("不能删除管理员角色");
        }
        Integer used = jdbc.queryForObject("select count(*) from sys_user_role where role_id = ?", Integer.class, roleId);
        if (used != null && used > 0) {
            throw new IllegalArgumentException("角色已分配给用户");
        }
        jdbc.update("delete from sys_role_menu where role_id = ?", roleId);
        roleMapper.deleteById(roleId);
    }

    /** 覆盖角色菜单，并补齐上级菜单 */
    private void replaceMenus(Long roleId, List<Long> menuIds) {
        jdbc.update("delete from sys_role_menu where role_id = ?", roleId);
        for (Long menuId : menuService.expand(menuIds)) {
            jdbc.update("insert into sys_role_menu (role_id, menu_id) values (?, ?)", roleId, menuId);
        }
    }

    /** 校验角色标识没有被其他角色占用 */
    private void assertKeyAvailable(String roleKey, Long roleId) {
        SysRole existing = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getRoleKey, roleKey));
        if (existing != null && (roleId == null || !existing.getRoleId().equals(roleId))) {
            throw new IllegalArgumentException("角色标识已存在");
        }
    }

    /** 按主键读取角色 */
    private SysRole required(Long roleId) {
        SysRole role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new IllegalArgumentException("角色不存在");
        }
        return role;
    }

    /** 整理角色标识，拒绝包含空格 */
    private String normalizeKey(String roleKey) {
        String value = roleKey.trim();
        if (value.contains(" ")) {
            throw new IllegalArgumentException("角色标识不能包含空格");
        }
        return value;
    }

    /** 校验状态只能是正常或停用 */
    private void assertStatus(String status) {
        if (!"0".equals(status) && !"1".equals(status)) {
            throw new IllegalArgumentException("状态不正确");
        }
    }

    /** 空白备注转成空字符串 */
    private String blankToEmpty(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim();
    }
}
