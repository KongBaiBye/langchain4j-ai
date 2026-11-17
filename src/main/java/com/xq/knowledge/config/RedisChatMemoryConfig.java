package com.xq.knowledge.config;

import com.xq.knowledge.repository.ChatMemoryKeys;
import com.xq.knowledge.repository.RedisChatMemoryStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

@Configuration
public class RedisChatMemoryConfig {

    private static final Logger log = LoggerFactory.getLogger(RedisChatMemoryConfig.class);

    /** 监听 Redis 过期，把闲置会话记忆写入数据库 */
    @Bean
    public RedisMessageListenerContainer chatMemoryListenerContainer(
            RedisConnectionFactory connectionFactory,
            RedisChatMemoryStore chatMemoryStore
    ) {
        enableExpireEvents(connectionFactory);
        RedisMessageListenerContainer container = new RedisMessageListenerContainer() {
            @Override
            /** Redis 暂时不可用时不阻断应用启动 */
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

    /** 打开键过期事件，已开启时不重复设置 */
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

    private static final class ChatMemoryExpirationListener implements MessageListener {

        private final RedisChatMemoryStore chatMemoryStore;

        private ChatMemoryExpirationListener(RedisChatMemoryStore chatMemoryStore) {
            this.chatMemoryStore = chatMemoryStore;
        }

        @Override
        /** 过期键属于会话记忆时，把内容落库 */
        public void onMessage(Message message, byte[] pattern) {
            String memoryId = ChatMemoryKeys.memoryIdOfTtlKey(new String(message.getBody(), StandardCharsets.UTF_8));
            if (memoryId != null) {
                chatMemoryStore.persistIfIdle(memoryId);
            }
        }
    }
}
