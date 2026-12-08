package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.UserSaveBo;
import com.xq.knowledge.domain.vo.RoleOptionVo;
import com.xq.knowledge.domain.vo.UserVo;

import java.util.List;

/** 用户及其角色分配的维护。 */
public interface UserService {

    /** 分页查询用户及其角色 */
    PageResult<UserVo> list(Long page, Long size);

    /** 查询可分配的启用角色 */
    List<RoleOptionVo> roleOptions();

    /** 新增用户并分配角色 */
    void create(UserSaveBo request);

    /** 修改用户并重新分配角色 */
    void update(Long userId, UserSaveBo request);

    /** 重置用户密码 */
    void resetPassword(Long userId, String password);

    /** 删除用户及其角色关系 */
    void delete(Long userId);

    /** 强制下线 */
    void kick(Long userId);
}
