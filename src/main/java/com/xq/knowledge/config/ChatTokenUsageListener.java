package com.xq.knowledge.config;

import com.xq.knowledge.service.ChatTokenUsageService;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 模型每次调用结束后写入 chat_token_usage（模型使用日志）。
 * <ul>
 *   <li>总耗时：onRequest 到 onResponse</li>
 *   <li>首字：流式由包装模型打点后换算；非流式一次返回，首字≈总耗时</li>
 * </ul>
 * OpenAI 自动配置会把本 Listener 挂到对话模型和流式模型上。
 */
@Component
@RequiredArgsConstructor
public class ChatTokenUsageListener implements ChatModelListener {

    /** 与同一次调用的 attributes 绑定，避免并发串台 */
    private static final Object ATTR_START_NANOS = new Object();
    private static final Object ATTR_STREAM = new Object();

    private final ChatTokenUsageService chatTokenUsageService;
    private final StreamFirstTokenTracker streamFirstTokenTracker;

    /** 请求发出时记下起点，并判断是否流式 */
    @Override
    public void onRequest(ChatModelRequestContext context) {
        context.attributes().put(ATTR_START_NANOS, System.nanoTime());
        context.attributes().put(ATTR_STREAM, detectStreaming());
    }

    /** 整次调用结束：汇总 token / 模型 / 流式 / 首字 / 总耗时 */
    @Override
    public void onResponse(ChatModelResponseContext context) {
        ChatResponse response = context.chatResponse();
        if (response == null) {
            return;
        }
        long durationMs = durationMs(context);
        boolean stream = Boolean.TRUE.equals(context.attributes().get(ATTR_STREAM));
        Long firstTokenMs = firstTokenMs(context, stream, durationMs);
        chatTokenUsageService.record(
                response.tokenUsage(),
                resolveModelName(response, context.chatRequest()),
                stream,
                firstTokenMs,
                durationMs);
    }

    /**
     * 首字毫秒 = 首包 nanoTime - 请求起点 nanoTime。
     * 流式若未打到首包（异常路径）则返回 null。
     */
    private Long firstTokenMs(ChatModelResponseContext context, boolean stream, long durationMs) {
        Object start = context.attributes().get(ATTR_START_NANOS);
        Long firstNanos = streamFirstTokenTracker.takeFirstTokenNanos(context.chatRequest());
        if (firstNanos != null && start instanceof Long startNanos) {
            return Math.max(0L, (firstNanos - startNanos) / 1_000_000L);
        }
        return stream ? null : durationMs;
    }

    /** 总耗时毫秒 */
    private static long durationMs(ChatModelResponseContext context) {
        Object start = context.attributes().get(ATTR_START_NANOS);
        if (!(start instanceof Long nanos)) {
            return 0L;
        }
        return Math.max(0L, (System.nanoTime() - nanos) / 1_000_000L);
    }

    /** 优先用响应里的模型名，否则用请求参数 */
    private static String resolveModelName(ChatResponse response, ChatRequest request) {
        if (StringUtils.hasText(response.modelName())) {
            return response.modelName();
        }
        if (request != null && request.parameters() != null && StringUtils.hasText(request.parameters().modelName())) {
            return request.parameters().modelName();
        }
        return null;
    }

    /** Listener 无官方流式标记，用调用栈判断是否走流式链路 */
    private static boolean detectStreaming() {
        return StackWalker.getInstance().walk(frames -> frames.anyMatch(frame -> {
            String name = frame.getClassName();
            return name.contains("StreamingChatModel")
                    || name.contains("StreamingRequestExecutor")
                    || name.contains("AiServiceStreamingResponseHandler");
        }));
    }
}
