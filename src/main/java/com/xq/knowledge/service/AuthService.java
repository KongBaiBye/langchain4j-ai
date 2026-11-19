package com.xq.knowledge.service;

import com.xq.knowledge.auth.LoginUser;
import com.xq.knowledge.domain.bo.LoginBo;
import com.xq.knowledge.domain.vo.LoginVo;
import com.xq.knowledge.domain.vo.MenuVo;
import com.xq.knowledge.domain.vo.ProfileVo;

import java.util.List;

/** 登录鉴权与当前用户资料、菜单。 */
public interface AuthService {

    /** 校验账号密码并签发登录令牌 */
    LoginVo login(LoginBo request);

    /** 使登录令牌失效 */
    void logout(String token);

    /** 根据令牌取出用户主键，失效或不存在时返回空 */
    Long userIdOf(String token);

    /** 装载登录用户及其角色、权限 */
    LoginUser loadUser(Long userId);

    /** 当前登录用户资料 */
    ProfileVo profile();

    /** 当前登录用户可见的菜单 */
    List<MenuVo> menus();
}
