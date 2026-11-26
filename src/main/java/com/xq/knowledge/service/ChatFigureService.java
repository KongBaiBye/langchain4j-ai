package com.xq.knowledge.service;

import com.xq.knowledge.rag.RetrievedFigureHolder;
import com.xq.knowledge.repository.RedisChatMemoryStore;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 把检索命中的图片附到流式回答末尾，并写进会话记忆。 */
@Service
@RequiredArgsConstructor
public class ChatFigureService {

    private final RetrievedFigureHolder figureHolder;
    private final RedisChatMemoryStore chatMemoryStore;
    /** 同一会话记忆回写串行化 */
    private final ConcurrentHashMap<String, Object> memoryLocks = new ConcurrentHashMap<>();

    /** 透传模型输出，结束时补上回答里还没有的图片 */
    public Flux<String> attach(String memoryId, Flux<String> tokens) {
        String requestId = UUID.randomUUID().toString();
        StringBuilder answered = new StringBuilder();
        return Flux.defer(() -> {
                    figureHolder.open(memoryId, requestId);
                    return tokens
                            .doOnNext(answered::append)
                            .concatWith(Flux.defer(() -> {
                                String extra = figureHolder.takeUnusedMarkdown(
                                        memoryId, requestId, answered.toString());
                                if (extra.isEmpty()) {
                                    return Flux.empty();
                                }
                                appendToLastAiMessage(memoryId, extra);
                                return Flux.just(extra);
                            }));
                })
                .doFinally(signal -> figureHolder.close(memoryId, requestId));
    }

    /** 把补上的图片写进最后一条助手消息，刷新历史也能看到 */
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
