package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.UserService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.domain.bo.UserSaveBo;
import com.xq.knowledge.domain.SysRole;
import com.xq.knowledge.domain.SysUser;
import com.xq.knowledge.domain.vo.RoleOptionVo;
import com.xq.knowledge.domain.vo.UserVo;
import com.xq.knowledge.mapper.SysRoleMapper;
import com.xq.knowledge.mapper.SysUserMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(
            SysUserMapper userMapper,
            SysRoleMapper roleMapper,
            JdbcTemplate jdbc,
            PasswordEncoder passwordEncoder
    ) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    /** 查询用户及其角色 */
    public List<UserVo> list() {
        List<SysUser> users = userMapper.selectList(Wrappers.<SysUser>lambdaQuery().orderByAsc(SysUser::getUserId));
        Map<Long, List<Long>> roleIds = new LinkedHashMap<>();
        Map<Long, List<String>> roleNames = new LinkedHashMap<>();
        jdbc.query("""
                select ur.user_id, r.role_id, r.role_name
                from sys_user_role ur
                join sys_role r on r.role_id = ur.role_id
                order by r.role_sort, r.role_id
                """, rs -> {
            long userId = rs.getLong(1);
            roleIds.computeIfAbsent(userId, key -> new ArrayList<>()).add(rs.getLong(2));
            roleNames.computeIfAbsent(userId, key -> new ArrayList<>()).add(rs.getString(3));
        });
        return users.stream()
                .map(user -> new UserVo(
                        user.getUserId(),
                        user.getUserName(),
                        user.getNickName(),
                        user.getStatus(),
                        user.getRemark(),
                        roleIds.getOrDefault(user.getUserId(), List.of()),
                        roleNames.getOrDefault(user.getUserId(), List.of())))
                .toList();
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
        assertStatus(request.status());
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
        user.setRemark(blankToEmpty(request.remark()));
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);
        replaceRoles(user.getUserId(), roleIds);
    }

    /** 修改用户并重新分配角色 */
    @Transactional
    public void update(Long userId, UserSaveBo request) {
        required(userId);
        String userName = normalizeName(request.userName());
        assertStatus(request.status());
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
                .set(SysUser::getRemark, blankToEmpty(request.remark()))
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

    /** 校验密码至少 6 位 */
    private void assertPassword(String password) {
        if (password.length() < 6) {
            throw new IllegalArgumentException("密码至少 6 位");
        }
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
