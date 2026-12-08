package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.SysOperLog;
import org.apache.ibatis.annotations.Mapper;

/** 操作日志 */
@Mapper
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {
}
