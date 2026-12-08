package com.xq.knowledge.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xq.knowledge.rag.CitationSource;
import com.xq.knowledge.rag.RetrievedFigureHolder;
import com.xq.knowledge.rag.RetrievedSourceHolder;
import com.xq.knowledge.repository.RedisChatMemoryStore;
import com.xq.knowledge.utils.SourceMarkers;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 流式回答结束后补图片与来源引用，并写进会话记忆。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatFigureService {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final RetrievedFigureHolder figureHolder;
    private final RetrievedSourceHolder sourceHolder;
    private final RedisChatMemoryStore chatMemoryStore;
    /** 同一会话记忆回写串行化 */
    private final ConcurrentHashMap<String, Object> memoryLocks = new ConcurrentHashMap<>();

    /** 透传模型输出，结束时补图片，再带上来源片段 */
    public Flux<String> attach(String memoryId, Flux<String> tokens) {
        String requestId = UUID.randomUUID().toString();
        StringBuilder answered = new StringBuilder();
        return Flux.defer(() -> {
                    figureHolder.open(memoryId, requestId);
                    sourceHolder.open(memoryId, requestId);
                    return tokens
                            .doOnNext(answered::append)
                            .concatWith(Flux.defer(() -> {
                                String extra = figureHolder.takeUnusedMarkdown(
                                        memoryId, requestId, answered.toString());
                                if (extra.isEmpty()) {
                                    return Flux.empty();
                                }
                                answered.append(extra);
                                appendToLastAiMessage(memoryId, extra);
                                return Flux.just(extra);
                            }))
                            .concatWith(Flux.defer(() -> emitSources(memoryId, requestId)));
                })
                .doFinally(signal -> {
                    figureHolder.close(memoryId, requestId);
                    sourceHolder.close(memoryId, requestId);
                });
    }

    /** 把本轮来源序列化成 SSE token，并追加到最后一条助手消息 */
    private Flux<String> emitSources(String memoryId, String requestId) {
        List<CitationSource> citations = sourceHolder.take(memoryId, requestId);
        if (citations.isEmpty()) {
            return Flux.empty();
        }
        try {
            String payload = SourceMarkers.PREFIX + JSON.writeValueAsString(citations);
            appendToLastAiMessage(memoryId, payload);
            return Flux.just(payload);
        } catch (Exception exception) {
            log.warn("序列化回答来源失败: {}", exception.getMessage());
            return Flux.empty();
        }
    }

    /** 把补上的图片或来源写进最后一条助手消息，刷新历史也能看到 */
    private void appendToLastAiMessage(String memoryId, String extra) {
        Object lock = memoryLocks.computeIfAbsent(memoryId, key -> new Object());
        synchronized (lock) {
            List<ChatMessage> messages = new ArrayList<>(chatMemoryStore.getMessages(memoryId));
            for (int i = messages.size() - 1; i >= 0; i--) {
                ChatMessage message = messages.get(i);
                if (message instanceof AiMessage aiMessage) {
                    String text = aiMessage.text() == null ? "" : aiMessage.text();
                    messages.set(i, AiMessage.from(text + extra));
                    chatMemoryStore.updateMessages(memoryId, messages);
                    return;
                }
            }
        }
    }
}
