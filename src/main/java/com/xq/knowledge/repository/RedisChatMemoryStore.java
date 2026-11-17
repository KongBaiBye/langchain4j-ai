package com.xq.knowledge.repository;

import com.xq.knowledge.domain.ChatMemory;
import com.xq.knowledge.mapper.ChatMemoryMapper;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class RedisChatMemoryStore implements ChatMemoryStore {

    private final StringRedisTemplate redisTemplate;
    private final ChatMemoryMapper chatMemoryMapper;

    /** 优先读 Redis，过期后回落到数据库。临时会话只读 Redis */
    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        String id = memoryId.toString();
        if (ChatMemoryKeys.isGuest(id)) {
            return readGuest(id);
        }
        String json = redisTemplate.opsForValue().get(ChatMemoryKeys.data(id));
        if (json != null && !Boolean.TRUE.equals(redisTemplate.hasKey(ChatMemoryKeys.ttl(id)))) {
            persistIfIdle(id);
            json = null;
        }
        if (json == null) {
            ChatMemory memory = chatMemoryMapper.selectById(id);
            if (memory != null) {
                json = memory.getMessagesJson();
                remember(id, json);
            }
        } else {
            redisTemplate.expire(ChatMemoryKeys.ttl(id), ChatMemoryKeys.TTL);
        }
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return questionsOnly(ChatMessageDeserializer.messagesFromJson(json));
    }

    /** 把最新对话写入 Redis，并刷新闲置时间。临时会话只保留 1 小时，不落库 */
    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String id = memoryId.toString();
        String json = ChatMessageSerializer.messagesToJson(questionsOnly(messages));
        if (ChatMemoryKeys.isGuest(id)) {
            redisTemplate.opsForValue().set(ChatMemoryKeys.guest(id), json, ChatMemoryKeys.GUEST_TTL);
            return;
        }
        remember(id, json);
    }

    /** 删除 Redis 和数据库中的对话记忆。临时会话只删 Redis */
    @Override
    public void deleteMessages(Object memoryId) {
        String id = memoryId.toString();
        if (ChatMemoryKeys.isGuest(id)) {
            redisTemplate.delete(ChatMemoryKeys.guest(id));
            return;
        }
        redisTemplate.delete(List.of(ChatMemoryKeys.data(id), ChatMemoryKeys.ttl(id)));
        chatMemoryMapper.deleteById(id);
    }

    /** 闲置超时后把 Redis 中的对话写入数据库 */
    public void persistIfIdle(String memoryId) {
        if (ChatMemoryKeys.isGuest(memoryId)) {
            return;
        }
        if (Boolean.TRUE.equals(redisTemplate.hasKey(ChatMemoryKeys.ttl(memoryId)))) {
            return;
        }
        String json = redisTemplate.opsForValue().get(ChatMemoryKeys.data(memoryId));
        if (json == null || json.isBlank()) {
            return;
        }
        ChatMemory memory = new ChatMemory();
        memory.setMemoryId(memoryId);
        memory.setMessagesJson(json);
        memory.setUpdateTime(LocalDateTime.now());
        chatMemoryMapper.insertOrUpdate(memory);
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(ChatMemoryKeys.ttl(memoryId)))) {
            redisTemplate.delete(ChatMemoryKeys.data(memoryId));
        }
    }

    /** 临时会话只存在 Redis，过期后就是空的 */
    private List<ChatMessage> readGuest(String memoryId) {
        String json = redisTemplate.opsForValue().get(ChatMemoryKeys.guest(memoryId));
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return questionsOnly(ChatMessageDeserializer.messagesFromJson(json));
    }

    /** 会话记忆只保留用户原话，不保存检索拼进去的资料 */
    private List<ChatMessage> questionsOnly(List<ChatMessage> messages) {
        return messages.stream().map(message -> {
            if (message instanceof UserMessage userMessage && userMessage.hasSingleText()) {
                String question = ChatMemoryText.question(userMessage.singleText());
                if (!question.equals(userMessage.singleText())) {
                    return UserMessage.from(question);
                }
            }
            return message;
        }).toList();
    }

    /** 写入对话内容并设置 30 分钟闲置标记 */
    private void remember(String memoryId, String json) {
        redisTemplate.opsForValue().set(ChatMemoryKeys.data(memoryId), json);
        redisTemplate.opsForValue().set(ChatMemoryKeys.ttl(memoryId), "1", ChatMemoryKeys.TTL);
    }
}
