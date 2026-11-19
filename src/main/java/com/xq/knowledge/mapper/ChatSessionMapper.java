package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.ChatSession;
import org.apache.ibatis.annotations.Mapper;

/** 聊天会话表 */
@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {
}
