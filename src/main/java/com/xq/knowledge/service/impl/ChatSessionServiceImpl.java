package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.ChatSessionService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.ChatSession;
import com.xq.knowledge.domain.vo.ChatSessionVo;
import com.xq.knowledge.domain.vo.ChatTurnVo;
import com.xq.knowledge.mapper.ChatSessionMapper;
import com.xq.knowledge.repository.RedisChatMemoryStore;
import com.xq.knowledge.utils.ChatMemoryKeys;
import com.xq.knowledge.utils.ChatMemoryText;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 聊天会话的创建、查询与删除。 */
@Service
@RequiredArgsConstructor
public class ChatSessionServiceImpl implements ChatSessionService {

    /** 新建会话的默认标题 */
    private static final String NEW_TITLE = "新会话";

    private final ChatSessionMapper sessionMapper;
    private final RedisChatMemoryStore chatMemoryStore;

    /** 为用户新建会话 */
    public ChatSessionVo create(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        ChatSession session = new ChatSession();
        session.setMemoryId(UUID.randomUUID().toString());
        session.setUserId(userId);
        session.setTitle(NEW_TITLE);
        session.setQuestionCount(0);
        session.setCreateTime(now);
        session.setUpdateTime(now);
        sessionMapper.insert(session);
        return toVo(session);
    }

    /** 查询用户的会话列表 */
    public List<ChatSessionVo> list(Long userId) {
        return sessionMapper.selectList(Wrappers.<ChatSession>lambdaQuery()
                        .eq(ChatSession::getUserId, userId)
                        .orderByDesc(ChatSession::getUpdateTime)
                        .orderByDesc(ChatSession::getMemoryId))
                .stream()
                .map(this::toVo)
                .toList();
    }

    /** 查询会话中的对话记录 */
    public List<ChatTurnVo> messages(Long userId, String memoryId) {
        owned(userId, memoryId);
        return turnsOf(memoryId);
    }

    /** 查询未登录临时会话的对话记录，不查数据库 */
    public List<ChatTurnVo> guestMessages(String memoryId) {
        if (!ChatMemoryKeys.isGuest(memoryId)) {
            throw new IllegalArgumentException("临时会话无效");
        }
        return turnsOf(memoryId);
    }

    /** 删除会话及其对话记录 */
    public void delete(Long userId, String memoryId) {
        owned(userId, memoryId);
        sessionMapper.deleteById(memoryId);
        chatMemoryStore.deleteMessages(memoryId);
    }

    /** 更新会话活动时间，累加提问数，首句消息作为标题 */
    public void touch(Long userId, String memoryId, String message) {
        ChatSession session = owned(userId, memoryId);
        ChatSession update = new ChatSession();
        update.setMemoryId(memoryId);
        if (NEW_TITLE.equals(session.getTitle())) {
            update.setTitle(abbreviate(message));
        }
        int count = session.getQuestionCount() == null ? 0 : Math.max(session.getQuestionCount(), 0);
        update.setQuestionCount(count + 1);
        update.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(update);
    }

    /** 读取属于该用户的会话 */
    private ChatSession owned(Long userId, String memoryId) {
        ChatSession session = sessionMapper.selectById(memoryId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new IllegalArgumentException("会话不存在");
        }
        return session;
    }

    /** 转成会话列表项 */
    private ChatSessionVo toVo(ChatSession session) {
        return new ChatSessionVo(session.getMemoryId(), session.getTitle(), session.getUpdateTime());
    }

    /** 读出一段对话里的用户和助手发言 */
    private List<ChatTurnVo> turnsOf(String memoryId) {
        List<ChatTurnVo> turns = new ArrayList<>();
        for (ChatMessage message : chatMemoryStore.getMessages(memoryId)) {
            ChatTurnVo turn = toTurn(message);
            if (turn != null) {
                turns.add(turn);
            }
        }
        return turns;
    }

    /** 把用户或助手消息转成一轮对话 */
    private ChatTurnVo toTurn(ChatMessage message) {
        if (message instanceof UserMessage userMessage && userMessage.hasSingleText()) {
            return new ChatTurnVo("user", ChatMemoryText.question(userMessage.singleText()));
        }
        if (message instanceof AiMessage aiMessage && aiMessage.text() != null && !aiMessage.text().isBlank()) {
            return new ChatTurnVo("assistant", aiMessage.text());
        }
        return null;
    }

    /** 用首句内容生成不超过 30 字的标题 */
    private String abbreviate(String message) {
        String compact = message.trim().replaceAll("\\s+", " ");
        return compact.length() <= 30 ? compact : compact.substring(0, 30);
    }
}
