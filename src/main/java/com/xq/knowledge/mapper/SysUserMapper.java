package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 系统用户表 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 按登录账号查询用户，包含密码密文 */
    @Select("""
            select user_id, user_name, nick_name, password, status
            from sys_user
            where user_name = #{userName}
            limit 1
            """)
    SysUser selectByUserName(String userName);
}
