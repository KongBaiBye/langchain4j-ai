package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.UserService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.common.Pages;
import com.xq.knowledge.utils.Passwords;
import com.xq.knowledge.utils.Text;
import cn.dev33.satoken.stp.StpUtil;
import com.xq.knowledge.domain.bo.UserSaveBo;
import com.xq.knowledge.domain.SysRole;
import com.xq.knowledge.domain.SysUser;
import com.xq.knowledge.domain.vo.RoleOptionVo;
import com.xq.knowledge.domain.vo.UserVo;
import com.xq.knowledge.mapper.SysRoleMapper;
import com.xq.knowledge.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 用户及其角色分配的维护。 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    /** 分页查询用户及其角色 */
    public PageResult<UserVo> list(Long page, Long size) {
        Page<SysUser> result = userMapper.selectPage(
                Pages.of(page, size),
                Wrappers.<SysUser>lambdaQuery().orderByAsc(SysUser::getUserId));
        List<SysUser> users = result.getRecords();
        Map<Long, List<Long>> roleIds = new LinkedHashMap<>();
        Map<Long, List<String>> roleNames = new LinkedHashMap<>();
        if (!users.isEmpty()) {
            String placeholders = users.stream().map(user -> "?").collect(Collectors.joining(","));
            Object[] args = users.stream().map(SysUser::getUserId).toArray();
            jdbc.query("""
                    select ur.user_id, r.role_id, r.role_name
                    from sys_user_role ur
                    join sys_role r on r.role_id = ur.role_id
                    where ur.user_id in (%s)
                    order by r.role_sort, r.role_id
                    """.formatted(placeholders), args, rs -> {
                long userId = rs.getLong(1);
                roleIds.computeIfAbsent(userId, key -> new ArrayList<>()).add(rs.getLong(2));
                roleNames.computeIfAbsent(userId, key -> new ArrayList<>()).add(rs.getString(3));
            });
        }
        List<UserVo> records = users.stream()
                .map(user -> new UserVo(
                        user.getUserId(),
                        user.getUserName(),
                        user.getNickName(),
                        user.getStatus(),
                        user.getRemark(),
                        roleIds.getOrDefault(user.getUserId(), List.of()),
                        roleNames.getOrDefault(user.getUserId(), List.of())))
                .toList();
        return new PageResult<>(records, (int) result.getTotal(), (int) result.getCurrent(), (int) result.getSize());
    }

    /** 查询可分配的启用角色 */
    public List<RoleOptionVo> roleOptions() {
        return roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                        .eq(SysRole::getStatus, "0")
                        .orderByAsc(SysRole::getRoleSort)
                        .orderByAsc(SysRole::getRoleId))
                .stream()
                .map(role -> new RoleOptionVo(role.getRoleId(), role.getRoleName()))
                .toList();
    }

    /** 新增用户并分配角色 */
    @Transactional
    public void create(UserSaveBo request) {
        String userName = normalizeName(request.userName());
        Text.requireFlag(request.status(), "状态不正确");
        if (request.password() == null || request.password().isBlank()) {
            throw new IllegalArgumentException("请填写密码");
        }
        assertPassword(request.password());
        if (userMapper.selectByUserName(userName) != null) {
            throw new IllegalArgumentException("账号已存在");
        }
        List<Long> roleIds = normalizeRoles(null, request.roleIds());
        SysUser user = new SysUser();
        user.setUserName(userName);
        user.setNickName(request.nickName().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setStatus(request.status());
        user.setRemark(Text.blankToEmpty(request.remark()));
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);
        replaceRoles(user.getUserId(), roleIds);
    }

    /** 修改用户并重新分配角色 */
    @Transactional
    public void update(Long userId, UserSaveBo request) {
        required(userId);
        String userName = normalizeName(request.userName());
        Text.requireFlag(request.status(), "状态不正确");
        if (userId == 1 && !"admin".equals(userName)) {
            throw new IllegalArgumentException("不能修改管理员账号");
        }
        if (userId == 1 && !"0".equals(request.status())) {
            throw new IllegalArgumentException("不能停用管理员");
        }
        SysUser existing = userMapper.selectByUserName(userName);
        if (existing != null && !existing.getUserId().equals(userId)) {
            throw new IllegalArgumentException("账号已存在");
        }
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getUserId, userId)
                .set(SysUser::getUserName, userName)
                .set(SysUser::getNickName, request.nickName().trim())
                .set(SysUser::getStatus, request.status())
                .set(SysUser::getRemark, Text.blankToEmpty(request.remark()))
                .set(SysUser::getUpdateTime, LocalDateTime.now()));
        replaceRoles(userId, normalizeRoles(userId, request.roleIds()));
    }

    /** 重置用户密码 */
    @Transactional
    public void resetPassword(Long userId, String password) {
        required(userId);
        assertPassword(password);
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setPassword(passwordEncoder.encode(password));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    /** 删除用户及其角色关系 */
    @Transactional
    public void delete(Long userId) {
        required(userId);
        if (userId == 1) {
            throw new IllegalArgumentException("不能删除管理员");
        }
        if (AuthContext.get().userId().equals(userId)) {
            throw new IllegalArgumentException("不能删除当前登录用户");
        }
        jdbc.update("delete from sys_user_role where user_id = ?", userId);
        userMapper.deleteById(userId);
        StpUtil.logout(userId);
    }

    /** 强制下线：踢掉该账号全部登录态 */
    @Override
    public void kick(Long userId) {
        required(userId);
        if (AuthContext.get().userId().equals(userId)) {
            throw new IllegalArgumentException("不能踢出当前登录用户");
        }
        StpUtil.logout(userId);
    }

    /** 覆盖用户的角色关系 */
    private void replaceRoles(Long userId, List<Long> roleIds) {
        jdbc.update("delete from sys_user_role where user_id = ?", userId);
        for (Long roleId : roleIds) {
            jdbc.update("insert into sys_user_role (user_id, role_id) values (?, ?)", userId, roleId);
        }
    }

    /** 去重并校验角色存在，管理员不能去掉管理员角色 */
    private List<Long> normalizeRoles(Long userId, List<Long> roleIds) {
        List<Long> distinct = roleIds == null ? new ArrayList<>() : roleIds.stream().distinct().toList();
        if (userId != null && userId == 1 && !distinct.contains(1L)) {
            throw new IllegalArgumentException("不能取消管理员的管理员角色");
        }
        if (!distinct.isEmpty()) {
            Long count = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().in(SysRole::getRoleId, distinct));
            if (count == null || count != distinct.size()) {
                throw new IllegalArgumentException("角色不存在");
            }
        }
        return distinct;
    }

    /** 按主键读取用户 */
    private SysUser required(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        return user;
    }

    /** 整理登录账号，拒绝包含空格 */
    private String normalizeName(String userName) {
        String value = userName.trim();
        if (value.contains(" ")) {
            throw new IllegalArgumentException("账号不能包含空格");
        }
        return value;
    }

    private void assertPassword(String password) {
        Passwords.assertStrong(password);
    }
}
