package com.xq.knowledge.config;

import com.xq.knowledge.utils.ChatMemoryKeys;
import com.xq.knowledge.repository.RedisChatMemoryStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
     * 登录会话闲置半小时后写入 MySQL。
     * 闲置时间靠 chat:memory:ttl: 这个键的过期来表示，所以要订阅 Redis 的键过期事件。
     * 未登录的临时会话用另一套键，到期直接丢弃，不经过这里。
     */
@Slf4j
@Configuration
public class RedisChatMemoryConfig {

    /**
     * 订阅所有库的键过期事件，消息体是过期的键名，只处理会话闲置键。
     * 启动时 Redis 连不上就只记日志，应用照常起来，这次监听不会建立，要重启后才能落库。
     */
    @Bean
    public RedisMessageListenerContainer chatMemoryListenerContainer(RedisConnectionFactory connectionFactory, RedisChatMemoryStore chatMemoryStore) {
        enableExpireEvents(connectionFactory);
        RedisMessageListenerContainer container = new RedisMessageListenerContainer() {
            /** Redis 暂时不可用时不阻断应用启动 */
            @Override
            public void start() {
                try {
                    super.start();
                } catch (RuntimeException exception) {
                    log.warn("Redis 过期监听没有连上，半小时后的会话记忆要等 Redis 可用才会写入数据库: {}", exception.getMessage());
                }
            }
        };
        container.setConnectionFactory(connectionFactory);
        container.setErrorHandler(throwable -> log.error("会话记忆落库失败", throwable));
        container.addMessageListener(new ChatMemoryExpirationListener(chatMemoryStore), new PatternTopic("__keyevent@*__:expired"));
        return container;
    }

    /**
     * 打开过期键事件通知。E 表示键事件，x 表示过期事件，拼起来是 Ex。
     * 已经是 A（全部事件），或者已经同时有 E 和 x，就不再改。
     * 这里改的是 Redis 当前进程的配置，没有写回配置文件，Redis 重启后可能失效。
     */
    private void enableExpireEvents(RedisConnectionFactory connectionFactory) {
        try (RedisConnection connection = connectionFactory.getConnection()) {
            Properties config = connection.serverCommands().getConfig("notify-keyspace-events");
            String current = config == null ? "" : config.getProperty("notify-keyspace-events", "");
            if (current.contains("A") || (current.contains("E") && current.contains("x"))) {
                return;
            }
            connection.serverCommands().setConfig("notify-keyspace-events", current + "Ex");
        } catch (RuntimeException exception) {
            log.warn("未能打开 Redis 过期通知，半小时后的会话记忆无法写入数据库: {}", exception.getMessage());
        }
    }

    /**
     * 闲置键过期后触发落库。仓储会再确认这个键已经不在，
     * 用户刚好又说话、键被重新放上时，不会把还在用的对话写走并删掉。
     */
    private static final class ChatMemoryExpirationListener implements MessageListener {

        private final RedisChatMemoryStore chatMemoryStore;

        /** 注入会话记忆仓储 */
        private ChatMemoryExpirationListener(RedisChatMemoryStore chatMemoryStore) {
            this.chatMemoryStore = chatMemoryStore;
        }

        /** 过期键属于会话记忆时，把内容落库 */
        @Override
        public void onMessage(Message message, byte[] pattern) {
            String memoryId = ChatMemoryKeys.memoryIdOfTtlKey(new String(message.getBody(), StandardCharsets.UTF_8));
            if (memoryId != null) {
                chatMemoryStore.persistIfIdle(memoryId);
            }
        }
    }
}
