package com.xq.knowledge.service;

import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.auth.LoginUser;
import com.xq.knowledge.auth.UnauthorizedException;
import com.xq.knowledge.domain.bo.LoginBo;
import com.xq.knowledge.domain.entity.SysUser;
import com.xq.knowledge.domain.vo.LoginVo;
import com.xq.knowledge.domain.vo.MenuVo;
import com.xq.knowledge.domain.vo.ProfileVo;
import com.xq.knowledge.mapper.SysUserMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final Duration TOKEN_TTL = Duration.ofHours(12);

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final MenuService menuService;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthService(
            SysUserMapper userMapper,
            PasswordEncoder passwordEncoder,
            JdbcTemplate jdbc,
            MenuService menuService
    ) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.menuService = menuService;
    }

    public LoginVo login(LoginBo request) {
        SysUser user = userMapper.selectByUserName(request.userName().trim());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("账号或密码错误");
        }
        if (!"0".equals(user.getStatus())) {
            throw new IllegalArgumentException("账号已停用");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, new Session(user.getUserId(), System.currentTimeMillis() + TOKEN_TTL.toMillis()));
        return new LoginVo(token, user.getUserName(), user.getNickName());
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            sessions.remove(token);
        }
    }

    public Long userIdOf(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        Session session = sessions.get(token);
        if (session == null) {
            return null;
        }
        if (session.expiresAt() < System.currentTimeMillis()) {
            sessions.remove(token);
            return null;
        }
        return session.userId();
    }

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

    public ProfileVo profile() {
        LoginUser user = AuthContext.get();
        return new ProfileVo(user.userId(), user.userName(), user.nickName(), user.roles(), user.permissions());
    }

    public List<MenuVo> menus() {
        return menuService.sidebar(AuthContext.get());
    }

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

    private record Session(long userId, long expiresAt) {
    }
}
