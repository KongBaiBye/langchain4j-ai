package com.xq.knowledge.repository;

/** 会话记忆正文处理：去掉检索拼进去的资料 */
public final class ChatMemoryText {

    /** 检索资料拼进用户消息时的分隔标记 */
    static final String RETRIEVAL_MARK = "\n\n请根据以下资料回答：";

    /** 工具类不允许实例化 */
    private ChatMemoryText() {
    }

    /** 去掉拼进提问里的检索资料，只留下用户原话 */
    public static String question(String text) {
        if (text == null) {
            return "";
        }
        int cut = text.indexOf(RETRIEVAL_MARK);
        return cut >= 0 ? text.substring(0, cut) : text;
    }
}
