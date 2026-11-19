package com.xq.knowledge.service;

import com.xq.knowledge.domain.vo.ChatSessionVo;
import com.xq.knowledge.domain.vo.ChatTurnVo;

import java.util.List;

/** 聊天会话的创建、查询与删除。 */
public interface ChatSessionService {

    /** 为用户新建会话 */
    ChatSessionVo create(Long userId);

    /** 查询用户的会话列表 */
    List<ChatSessionVo> list(Long userId);

    /** 查询会话中的对话记录 */
    List<ChatTurnVo> messages(Long userId, String memoryId);

    /** 查询未登录临时会话的对话记录，不查数据库 */
    List<ChatTurnVo> guestMessages(String memoryId);

    /** 删除会话及其对话记录 */
    void delete(Long userId, String memoryId);

    /** 更新会话活动时间，首句消息作为标题 */
    void touch(Long userId, String memoryId, String message);
}
