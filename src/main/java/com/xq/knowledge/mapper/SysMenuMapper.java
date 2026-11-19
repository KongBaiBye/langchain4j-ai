package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.SysMenu;
import org.apache.ibatis.annotations.Mapper;

/** 系统菜单表 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {
}
