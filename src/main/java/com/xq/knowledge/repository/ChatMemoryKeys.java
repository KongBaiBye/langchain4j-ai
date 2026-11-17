package com.xq.knowledge.repository;

import java.time.Duration;

public final class ChatMemoryKeys {

    public static final Duration TTL = Duration.ofMinutes(30);
    private static final String DATA_PREFIX = "chat:memory:";
    private static final String TTL_PREFIX = "chat:memory:ttl:";

    private ChatMemoryKeys() {
    }

    public static String data(String memoryId) {
        return DATA_PREFIX + memoryId;
    }

    public static String ttl(String memoryId) {
        return TTL_PREFIX + memoryId;
    }

    public static String memoryIdOfTtlKey(String key) {
        if (key == null || !key.startsWith(TTL_PREFIX)) {
            return null;
        }
        String memoryId = key.substring(TTL_PREFIX.length());
        return memoryId.isEmpty() ? null : memoryId;
    }
}
