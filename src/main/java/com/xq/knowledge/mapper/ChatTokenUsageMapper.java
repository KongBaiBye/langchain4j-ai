package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.ChatTokenUsage;
import org.apache.ibatis.annotations.Mapper;

/** 聊天 token 用量表 */
@Mapper
public interface ChatTokenUsageMapper extends BaseMapper<ChatTokenUsage> {
}
