package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.AuthService;
import com.xq.knowledge.service.MenuService;

import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.auth.LoginUser;
import com.xq.knowledge.auth.UnauthorizedException;
import com.xq.knowledge.domain.bo.LoginBo;
import com.xq.knowledge.domain.SysUser;
import com.xq.knowledge.domain.vo.LoginVo;
import com.xq.knowledge.domain.vo.MenuVo;
import com.xq.knowledge.domain.vo.ProfileVo;
import com.xq.knowledge.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/** 登录鉴权与当前用户资料、菜单。 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /** 登录令牌有效期 */
    private static final Duration TOKEN_TTL = Duration.ofHours(12);
    /** Redis 中登录令牌键前缀 */
    private static final String TOKEN_PREFIX = "auth:token:";

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final MenuService menuService;
    private final StringRedisTemplate redisTemplate;

    /** 校验账号密码并签发登录令牌 */
    public LoginVo login(LoginBo request) {
        SysUser user = userMapper.selectByUserName(request.userName().trim());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("账号或密码错误");
        }
        if (!"0".equals(user.getStatus())) {
            throw new IllegalArgumentException("账号已停用");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(TOKEN_PREFIX + token, String.valueOf(user.getUserId()), TOKEN_TTL);
        return new LoginVo(token, user.getUserName(), user.getNickName());
    }

    /** 使登录令牌失效 */
    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            redisTemplate.delete(TOKEN_PREFIX + token);
        }
    }

    /** 根据令牌取出用户主键，失效或不存在时返回空 */
    public Long userIdOf(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String userId = redisTemplate.opsForValue().get(TOKEN_PREFIX + token);
        if (userId == null || userId.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(userId);
        } catch (NumberFormatException exception) {
            redisTemplate.delete(TOKEN_PREFIX + token);
            return null;
        }
    }

    /** 装载登录用户及其角色、权限 */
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
    public ProfileVo profile() {
        LoginUser user = AuthContext.get();
        return new ProfileVo(user.userId(), user.userName(), user.nickName(), user.roles(), user.permissions());
    }

    /** 当前登录用户可见的菜单 */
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
