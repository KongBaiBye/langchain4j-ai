package com.xq.knowledge.repository;

public final class ChatMemoryText {

    static final String RETRIEVAL_MARK = "\n\n请根据以下资料回答：";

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
