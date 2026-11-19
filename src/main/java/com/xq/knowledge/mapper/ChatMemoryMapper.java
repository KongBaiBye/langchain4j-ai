package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.ChatMemory;
import org.apache.ibatis.annotations.Mapper;

/** 对话记忆表 */
@Mapper
public interface ChatMemoryMapper extends BaseMapper<ChatMemory> {
}
