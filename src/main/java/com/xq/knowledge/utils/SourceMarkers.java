package com.xq.knowledge.utils;

/** 流式通道与会话记忆里的来源标记 */
public final class SourceMarkers {

    /** SSE / 记忆正文中来源 JSON 的前缀 */
    public static final String PREFIX = "[[SOURCES]]";

    /** 禁止实例化 */
    private SourceMarkers() {
    }

    /** 去掉正文末尾的来源标记，只留回答文本 */
    public static String strip(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        int cut = text.indexOf(PREFIX);
        return cut >= 0 ? text.substring(0, cut) : text;
    }

    /** 解析标记后的 JSON；没有则返回 null */
    public static String jsonOf(String text) {
        if (text == null) {
            return null;
        }
        int cut = text.indexOf(PREFIX);
        if (cut < 0) {
            return null;
        }
        String json = text.substring(cut + PREFIX.length()).trim();
        return json.isEmpty() ? null : json;
    }
}
