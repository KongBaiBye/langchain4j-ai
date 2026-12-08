package com.xq.knowledge.rag;

import com.xq.knowledge.utils.FigureMarkdown;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** 暂存本轮检索命中的图片 Markdown，按会话编号 + 本轮请求编号关联。 */
@Component
public class RetrievedFigureHolder {

    private final ConcurrentHashMap<String, List<String>> figures = new ConcurrentHashMap<>();
    /** 当前线程正在处理的图片缓存键（memoryId:requestId） */
    private final ThreadLocal<String> currentKey = new ThreadLocal<>();

    /** 开始一轮提问，绑定本线程的缓存键 */
    public void open(String memoryId, String requestId) {
        if (memoryId == null || memoryId.isBlank() || requestId == null || requestId.isBlank()) {
            return;
        }
        currentKey.set(key(memoryId, requestId));
    }

    /** 记下本轮检索到的图片；优先用当前请求键，没有则退回会话编号 */
    public void remember(String memoryId, List<String> markdown) {
        String storageKey = storageKey(memoryId);
        if (storageKey == null) {
            return;
        }
        if (markdown == null || markdown.isEmpty()) {
            figures.remove(storageKey);
            return;
        }
        figures.put(storageKey, List.copyOf(markdown));
    }

    /** 取出回答里还没有的图片 Markdown，并清掉本轮缓存 */
    public String takeUnusedMarkdown(String memoryId, String requestId, String answer) {
        if (memoryId == null || memoryId.isBlank() || requestId == null || requestId.isBlank()) {
            return "";
        }
        // 工具可能在别的线程执行，remember 会落到 memoryId；优先取本轮键
        List<String> markdown = figures.remove(key(memoryId, requestId));
        if (markdown == null) {
            markdown = figures.remove(memoryId);
        }
        return FigureMarkdown.unusedBlock(markdown, answer);
    }

    /** 结束本轮，清掉缓存键与 ThreadLocal */
    public void close(String memoryId, String requestId) {
        if (memoryId != null && !memoryId.isBlank() && requestId != null && !requestId.isBlank()) {
            figures.remove(key(memoryId, requestId));
        }
        currentKey.remove();
    }

    /** 优先用本线程绑定的请求键，否则退回会话编号 */
    private String storageKey(String memoryId) {
        String bound = currentKey.get();
        if (bound != null && !bound.isBlank()) {
            return bound;
        }
        if (memoryId == null || memoryId.isBlank()) {
            return null;
        }
        return memoryId;
    }

    /** 拼出 memoryId:requestId 形式的缓存键 */
    private static String key(String memoryId, String requestId) {
        return memoryId + ":" + requestId;
    }
}
