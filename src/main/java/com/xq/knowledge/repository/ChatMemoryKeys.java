package com.xq.knowledge.repository;

import java.time.Duration;
import java.util.regex.Pattern;

/** 会话记忆相关的 Redis 键名与 TTL 约定 */
public final class ChatMemoryKeys {

    /** 对话在 Redis 中闲置多久后落库 */
    public static final Duration TTL = Duration.ofMinutes(30);
    /** 未登录的临时对话在 Redis 中保留多久，到期直接丢掉 */
    public static final Duration GUEST_TTL = Duration.ofHours(1);
    /** 临时会话编号格式：guest- 加 UUID */
    private static final Pattern GUEST_ID = Pattern.compile(
            "guest-[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    /** 登录会话对话内容的键前缀 */
    private static final String DATA_PREFIX = "chat:memory:";
    /** 登录会话闲置标记的键前缀 */
    private static final String TTL_PREFIX = "chat:memory:ttl:";
    /** 临时会话对话内容的键前缀 */
    private static final String GUEST_PREFIX = "chat:guest:";

    /** 工具类不允许实例化 */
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

    /** 未登录临时会话的编号，只接受浏览器生成的 guest-uuid */
    public static boolean isGuest(String memoryId) {
        return memoryId != null && GUEST_ID.matcher(memoryId).matches();
    }

    /** 临时对话内容的 Redis 键，和登录会话分开，避免被落库 */
    public static String guest(String memoryId) {
        return GUEST_PREFIX + memoryId;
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
