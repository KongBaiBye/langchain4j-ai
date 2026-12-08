package com.xq.knowledge.utils;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;

import java.util.List;

/** Token 用量估算 */
public final class TokenEstimate {

    /** 估算结果 */
    public record Result(
            /**
             * 估算的 token 数
             */
            long tokens,
            /**
             * 用户提问条数
             */
            long questions
    ) {
    }

    /** 禁止实例化 */
    private TokenEstimate() {
    }

    /** 从一段已保存的对话 JSON 估算 token，坏数据按 0 计 */
    public static Result ofJson(String json) {
        if (json == null || json.isBlank()) {
            return new Result(0, 0);
        }
        try {
            return ofMessages(ChatMessageDeserializer.messagesFromJson(json));
        } catch (RuntimeException exception) {
            return new Result(0, 0);
        }
    }

    /** 统计提问和回答的正文。检索拼进去的资料不计入 */
    public static Result ofMessages(List<ChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return new Result(0, 0);
        }
        long tokens = 0;
        long questions = 0;
        for (ChatMessage message : messages) {
            String text = textOf(message);
            if (message instanceof UserMessage) {
                text = ChatMemoryText.question(text);
                if (text.isBlank()) {
                    continue;
                }
                questions++;
            } else if (message instanceof AiMessage) {
                text = SourceMarkers.strip(text);
                if (text.isBlank()) {
                    continue;
                }
            } else if (text.isBlank()) {
                continue;
            }
            tokens += ofText(text);
        }
        return new Result(tokens, questions);
    }

    /**
     * 汉字、假名、韩文各算 1 个 token，其余非空白字符按 4 个字符 1 个 token。
     * 这是估算，不是模型返回的实际用量。
     */
    public static long ofText(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int cjk = 0;
        int other = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                continue;
            }
            if (isCjk(c)) {
                cjk++;
            } else {
                other++;
            }
        }
        return cjk + (other + 3L) / 4L;
    }

    /** 取出消息正文 */
    private static String textOf(ChatMessage message) {
        if (message instanceof UserMessage userMessage && userMessage.hasSingleText()) {
            return userMessage.singleText();
        }
        if (message instanceof AiMessage aiMessage && aiMessage.text() != null) {
            return aiMessage.text();
        }
        if (message instanceof SystemMessage systemMessage && systemMessage.text() != null) {
            return systemMessage.text();
        }
        return "";
    }

    /** 是否为中日韩文字 */
    private static boolean isCjk(char c) {
        Character.UnicodeScript script = Character.UnicodeScript.of(c);
        return script == Character.UnicodeScript.HAN
                || script == Character.UnicodeScript.HIRAGANA
                || script == Character.UnicodeScript.KATAKANA
                || script == Character.UnicodeScript.HANGUL;
    }
}
