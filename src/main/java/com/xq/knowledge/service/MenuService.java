package com.xq.knowledge.service;

import com.xq.knowledge.auth.LoginUser;
import com.xq.knowledge.domain.bo.MenuSaveBo;
import com.xq.knowledge.domain.vo.MenuVo;

import java.util.List;

/** 菜单树的查询与维护。 */
public interface MenuService {

    /** 查询全部菜单树 */
    List<MenuVo> tree();

    /** 查询当前用户侧边栏可见菜单 */
    List<MenuVo> sidebar(LoginUser user);

    /** 补齐菜单的上级节点 */
    List<Long> expand(List<Long> menuIds);

    /** 新增菜单 */
    void create(MenuSaveBo request);

    /** 修改菜单 */
    void update(Long menuId, MenuSaveBo request);

    /** 删除没有子节点的菜单 */
    void delete(Long menuId);
}
