package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("""
            select user_id, user_name, nick_name, password, status
            from sys_user
            where user_name = #{userName}
            limit 1
            """)
    SysUser selectByUserName(String userName);
}
