package com.xq.knowledge.common;

/** 文本工具方法 */
public final class Text {

    /** 禁止实例化 */
    private Text() {
    }

    /** 空白转成空字符串 */
    public static String blankToEmpty(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim();
    }

    /** 空白转成空 */
    public static String blankToNull(String value) {
        String text = blankToEmpty(value);
        return text.isEmpty() ? null : text;
    }

    /** 校验只能是 0 或 1 */
    public static void requireFlag(String value, String message) {
        if (!"0".equals(value) && !"1".equals(value)) {
            throw new IllegalArgumentException(message);
        }
    }
}
