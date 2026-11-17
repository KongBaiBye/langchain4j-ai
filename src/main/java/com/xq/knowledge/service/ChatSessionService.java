package com.xq.knowledge.service;

import com.xq.knowledge.domain.vo.ChatSessionVo;
import com.xq.knowledge.domain.vo.ChatTurnVo;

import java.util.List;

public interface ChatSessionService {

    /** 为用户新建会话 */
    ChatSessionVo create(Long userId);

    /** 查询用户的会话列表 */
    List<ChatSessionVo> list(Long userId);

    /** 查询会话中的对话记录 */
    List<ChatTurnVo> messages(Long userId, String memoryId);

    /** 删除会话及其对话记录 */
    void delete(Long userId, String memoryId);

    /** 更新会话活动时间，首句消息作为标题 */
    void touch(Long userId, String memoryId, String message);
}
