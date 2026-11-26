package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.RoleSaveBo;
import com.xq.knowledge.domain.vo.RoleVo;

/** 角色及其菜单分配的维护。 */
public interface RoleService {

    /** 分页查询角色及其菜单 */
    PageResult<RoleVo> list(Long page, Long size);

    /** 新增角色并分配菜单 */
    void create(RoleSaveBo request);

    /** 修改角色并重新分配菜单 */
    void update(Long roleId, RoleSaveBo request);

    /** 删除未被用户使用的角色 */
    void delete(Long roleId);
}
