package com.xq.knowledge.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.auth.LoginUser;
import com.xq.knowledge.auth.UnauthorizedException;
import com.xq.knowledge.domain.SysUser;
import com.xq.knowledge.domain.bo.LoginBo;
import com.xq.knowledge.domain.vo.LoginVo;
import com.xq.knowledge.domain.vo.MenuVo;
import com.xq.knowledge.domain.vo.ProfileVo;
import com.xq.knowledge.mapper.SysUserMapper;
import com.xq.knowledge.service.AuthService;
import com.xq.knowledge.service.LoginLockService;
import com.xq.knowledge.service.LoginLogService;
import com.xq.knowledge.service.MenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

/** 登录鉴权与当前用户资料、菜单。 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final MenuService menuService;
    private final LoginLogService loginLogService;
    private final LoginLockService loginLockService;

    /** 校验账号密码并用 Sa-Token 签发登录令牌 */
    @Override
    public LoginVo login(LoginBo request) {
        String userName = request.userName() == null ? "" : request.userName().trim();
        loginLockService.assertNotLocked(userName);
        SysUser user = userMapper.selectByUserName(userName);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            String nick = user == null || user.getNickName() == null ? "" : user.getNickName();
            loginLockService.onFailure(userName);
            loginLogService.record(userName, nick, false, "账号或密码错误");
            throw new IllegalArgumentException("账号或密码错误");
        }
        if (!"0".equals(user.getStatus())) {
            loginLogService.record(userName, user.getNickName(), false, "账号已停用");
            throw new IllegalArgumentException("账号已停用");
        }
        loginLockService.onSuccess(userName);
        StpUtil.login(user.getUserId());
        loginLogService.record(user.getUserName(), user.getNickName(), true, "登录成功");
        return new LoginVo(StpUtil.getTokenValue(), user.getUserName(), user.getNickName());
    }

    /** 使当前登录令牌失效 */
    @Override
    public void logout() {
        LoginUser user = AuthContext.get();
        String userName = user == null ? "" : user.userName();
        String nickName = user == null ? "" : user.nickName();
        if (StpUtil.isLogin()) {
            StpUtil.logout();
        }
        loginLogService.record(userName, nickName, true, "退出成功");
    }

    /** 装载登录用户及其角色、权限 */
    @Override
    public LoginUser loadUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || !"0".equals(user.getStatus())) {
            throw new UnauthorizedException("请先登录");
        }
        List<String> roles = jdbc.query("""
                select r.role_key
                from sys_role r
                join sys_user_role ur on ur.role_id = r.role_id
                where ur.user_id = ? and r.status = '0'
                """, (rs, row) -> rs.getString(1), userId);
        List<String> permissions = roles.contains("admin") ? List.of("*:*:*") : permissionsOf(userId);
        return new LoginUser(user.getUserId(), user.getUserName(), user.getNickName(), roles, permissions);
    }

    /** 当前登录用户资料 */
    @Override
    public ProfileVo profile() {
        LoginUser user = AuthContext.get();
        return new ProfileVo(user.userId(), user.userName(), user.nickName(), user.roles(), user.permissions());
    }

    /** 当前登录用户可见的菜单 */
    @Override
    public List<MenuVo> menus() {
        return menuService.sidebar(AuthContext.get());
    }

    /** 汇总用户通过角色获得的权限标识 */
    private List<String> permissionsOf(Long userId) {
        return jdbc.query("""
                select distinct m.perms
                from sys_menu m
                join sys_role_menu rm on rm.menu_id = m.menu_id
                join sys_user_role ur on ur.role_id = rm.role_id
                join sys_role r on r.role_id = ur.role_id
                where ur.user_id = ? and r.status = '0' and m.status = '0'
                  and m.perms is not null and m.perms <> ''
                """, (rs, row) -> rs.getString(1), userId);
    }
}
