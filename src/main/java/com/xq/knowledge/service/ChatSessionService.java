package com.xq.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.entity.ChatSession;
import com.xq.knowledge.domain.vo.ChatSessionVo;
import com.xq.knowledge.domain.vo.ChatTurnVo;
import com.xq.knowledge.mapper.ChatSessionMapper;
import com.xq.knowledge.repository.RedisChatMemoryStore;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ChatSessionService {

    private static final String NEW_TITLE = "新会话";

    private final ChatSessionMapper sessionMapper;
    private final RedisChatMemoryStore chatMemoryStore;

    public ChatSessionService(ChatSessionMapper sessionMapper, RedisChatMemoryStore chatMemoryStore) {
        this.sessionMapper = sessionMapper;
        this.chatMemoryStore = chatMemoryStore;
    }

    public ChatSessionVo create(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        ChatSession session = new ChatSession();
        session.setMemoryId(UUID.randomUUID().toString());
        session.setUserId(userId);
        session.setTitle(NEW_TITLE);
        session.setCreateTime(now);
        session.setUpdateTime(now);
        sessionMapper.insert(session);
        return toVo(session);
    }

    public List<ChatSessionVo> list(Long userId) {
        return sessionMapper.selectList(Wrappers.<ChatSession>lambdaQuery()
                        .eq(ChatSession::getUserId, userId)
                        .orderByDesc(ChatSession::getUpdateTime)
                        .orderByDesc(ChatSession::getMemoryId))
                .stream()
                .map(this::toVo)
                .toList();
    }

    public List<ChatTurnVo> messages(Long userId, String memoryId) {
        owned(userId, memoryId);
        List<ChatTurnVo> turns = new ArrayList<>();
        for (ChatMessage message : chatMemoryStore.getMessages(memoryId)) {
            ChatTurnVo turn = toTurn(message);
            if (turn != null) {
                turns.add(turn);
            }
        }
        return turns;
    }

    public void touch(Long userId, String memoryId, String message) {
        ChatSession session = owned(userId, memoryId);
        ChatSession update = new ChatSession();
        update.setMemoryId(memoryId);
        if (NEW_TITLE.equals(session.getTitle())) {
            update.setTitle(abbreviate(message));
        }
        update.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(update);
    }

    private ChatSession owned(Long userId, String memoryId) {
        ChatSession session = sessionMapper.selectById(memoryId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new IllegalArgumentException("会话不存在");
        }
        return session;
    }

    private ChatSessionVo toVo(ChatSession session) {
        return new ChatSessionVo(session.getMemoryId(), session.getTitle(), session.getUpdateTime());
    }

    private ChatTurnVo toTurn(ChatMessage message) {
        if (message instanceof UserMessage userMessage && userMessage.hasSingleText()) {
            return new ChatTurnVo("user", userMessage.singleText());
        }
        if (message instanceof AiMessage aiMessage && aiMessage.text() != null && !aiMessage.text().isBlank()) {
            return new ChatTurnVo("assistant", aiMessage.text());
        }
        return null;
    }

    private String abbreviate(String message) {
        String compact = message.trim().replaceAll("\\s+", " ");
        return compact.length() <= 30 ? compact : compact.substring(0, 30);
    }
}
