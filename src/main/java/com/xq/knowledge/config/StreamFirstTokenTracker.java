package com.xq.knowledge.config;

import dev.langchain4j.model.chat.request.ChatRequest;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 流式「首字」时间暂存。
 * Listener 只有整次结束回调，拿不到首包；包装模型在首个输出片段打点后写到这里，
 * 用同一 ChatRequest 实例关联，结束时再取出算成毫秒入库。
 */
@Component
public class StreamFirstTokenTracker {

    /** key 必须是本次 doChat 传入的同一个 ChatRequest */
    private final ConcurrentHashMap<ChatRequest, Long> firstTokenNanos = new ConcurrentHashMap<>();

    /** 第一次收到输出片段时记下 nanoTime；已有则不改 */
    public void markFirstToken(ChatRequest request) {
        if (request != null) {
            firstTokenNanos.putIfAbsent(request, System.nanoTime());
        }
    }

    /** 取出并清除首包时间戳；没有打过点则返回 null */
    public Long takeFirstTokenNanos(ChatRequest request) {
        if (request == null) {
            return null;
        }
        return firstTokenNanos.remove(request);
    }

    /** 流式失败时清掉，避免 map 泄漏 */
    public void discard(ChatRequest request) {
        if (request != null) {
            firstTokenNanos.remove(request);
        }
    }
}
