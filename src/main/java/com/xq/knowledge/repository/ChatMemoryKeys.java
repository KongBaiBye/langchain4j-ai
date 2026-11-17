package com.xq.knowledge.repository;

import java.time.Duration;

public final class ChatMemoryKeys {

    /** 对话在 Redis 中闲置多久后落库 */
    public static final Duration TTL = Duration.ofMinutes(30);
    private static final String DATA_PREFIX = "chat:memory:";
    private static final String TTL_PREFIX = "chat:memory:ttl:";

    private ChatMemoryKeys() {
    }

    /** 对话内容的 Redis 键 */
    public static String data(String memoryId) {
        return DATA_PREFIX + memoryId;
    }

    /** 对话闲置标记的 Redis 键 */
    public static String ttl(String memoryId) {
        return TTL_PREFIX + memoryId;
    }

    /** 从过期的闲置键还原会话编号 */
    public static String memoryIdOfTtlKey(String key) {
        if (key == null || !key.startsWith(TTL_PREFIX)) {
            return null;
        }
        String memoryId = key.substring(TTL_PREFIX.length());
        return memoryId.isEmpty() ? null : memoryId;
    }
}
