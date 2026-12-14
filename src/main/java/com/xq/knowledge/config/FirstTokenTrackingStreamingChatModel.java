package com.xq.knowledge.config;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.model.ModelProvider;
import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.CompleteToolCall;
import dev.langchain4j.model.chat.response.PartialResponse;
import dev.langchain4j.model.chat.response.PartialResponseContext;
import dev.langchain4j.model.chat.response.PartialThinking;
import dev.langchain4j.model.chat.response.PartialThinkingContext;
import dev.langchain4j.model.chat.response.PartialToolCall;
import dev.langchain4j.model.chat.response.PartialToolCallContext;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 流式模型包装器：在首个输出片段（正文 / thinking / tool call）时记录「首字」时刻。
 * 真正请求仍交给底层 openAiStreamingChatModel；Listener 在 onResponse 时从 Tracker 取走时间戳。
 */
public class FirstTokenTrackingStreamingChatModel implements StreamingChatModel {

    private final StreamingChatModel delegate;
    private final StreamFirstTokenTracker tracker;

    public FirstTokenTrackingStreamingChatModel(StreamingChatModel delegate, StreamFirstTokenTracker tracker) {
        this.delegate = delegate;
        this.tracker = tracker;
    }

    @Override
    public void doChat(ChatRequest request, StreamingChatResponseHandler handler) {
        // 同一轮只打一次点；后续 partial 不再改 Tracker
        AtomicBoolean marked = new AtomicBoolean(false);
        delegate.doChat(request, new StreamingChatResponseHandler() {
            private void mark() {
                if (marked.compareAndSet(false, true)) {
                    tracker.markFirstToken(request);
                }
            }

            @Override
            public void onPartialResponse(String partialResponse) {
                mark();
                handler.onPartialResponse(partialResponse);
            }

            @Override
            public void onPartialResponse(PartialResponse partialResponse, PartialResponseContext context) {
                mark();
                handler.onPartialResponse(partialResponse, context);
            }

            @Override
            public void onPartialThinking(PartialThinking partialThinking) {
                mark();
                handler.onPartialThinking(partialThinking);
            }

            @Override
            public void onPartialThinking(PartialThinking partialThinking, PartialThinkingContext context) {
                mark();
                handler.onPartialThinking(partialThinking, context);
            }

            @Override
            public void onPartialToolCall(PartialToolCall partialToolCall) {
                // 工具调用轮也可能先出 tool call，仍算本轮「首包」
                mark();
                handler.onPartialToolCall(partialToolCall);
            }

            @Override
            public void onPartialToolCall(PartialToolCall partialToolCall, PartialToolCallContext context) {
                mark();
                handler.onPartialToolCall(partialToolCall, context);
            }

            @Override
            public void onCompleteToolCall(CompleteToolCall completeToolCall) {
                handler.onCompleteToolCall(completeToolCall);
            }

            @Override
            public void onUnmappedRawEvent(Object event) {
                handler.onUnmappedRawEvent(event);
            }

            @Override
            public void onCompleteResponse(ChatResponse completeResponse) {
                handler.onCompleteResponse(completeResponse);
            }

            @Override
            public void onError(Throwable error) {
                tracker.discard(request);
                handler.onError(error);
            }
        });
    }

    @Override
    public ChatRequestParameters defaultRequestParameters() {
        return delegate.defaultRequestParameters();
    }

    @Override
    public List<ChatModelListener> listeners() {
        return delegate.listeners();
    }

    @Override
    public ModelProvider provider() {
        return delegate.provider();
    }

    @Override
    public Set<Capability> supportedCapabilities() {
        return delegate.supportedCapabilities();
    }

    @Override
    public void chat(String userMessage, StreamingChatResponseHandler handler) {
        StreamingChatModel.super.chat(userMessage, handler);
    }

    @Override
    public void chat(List<ChatMessage> messages, StreamingChatResponseHandler handler) {
        StreamingChatModel.super.chat(messages, handler);
    }
}
