package com.xq.knowledge.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** 暂存本轮检索命中的来源片段，按会话 + 请求编号关联。 */
@Component
public class RetrievedSourceHolder {

    /** 按缓存键保存的来源列表 */
    private final ConcurrentHashMap<String, List<CitationSource>> sources = new ConcurrentHashMap<>();
    /** 当前线程正在处理的缓存键（memoryId:requestId） */
    private final ThreadLocal<String> currentKey = new ThreadLocal<>();

    /** 开始一轮提问，绑定本线程的缓存键 */
    public void open(String memoryId, String requestId) {
        if (memoryId == null || memoryId.isBlank() || requestId == null || requestId.isBlank()) {
            return;
        }
        currentKey.set(key(memoryId, requestId));
    }

    /** 记下本轮检索到的来源；多次调用会按 snippet 去重合并 */
    public void remember(String memoryId, List<CitationSource> citations) {
        String storageKey = storageKey(memoryId);
        if (storageKey == null || citations == null || citations.isEmpty()) {
            return;
        }
        sources.merge(storageKey, List.copyOf(citations), RetrievedSourceHolder::merge);
    }

    /** 取出并清掉本轮来源；工具若在其他线程写入，会回退到 memoryId 键 */
    public List<CitationSource> take(String memoryId, String requestId) {
        if (memoryId == null || memoryId.isBlank() || requestId == null || requestId.isBlank()) {
            return List.of();
        }
        List<CitationSource> rows = sources.remove(key(memoryId, requestId));
        if (rows == null) {
            rows = sources.remove(memoryId);
        }
        return rows == null ? List.of() : rows;
    }

    /** 结束本轮，清掉缓存键与 ThreadLocal */
    public void close(String memoryId, String requestId) {
        if (memoryId != null && !memoryId.isBlank() && requestId != null && !requestId.isBlank()) {
            sources.remove(key(memoryId, requestId));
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

    /** 合并多次检索，按 snippet 去重保序 */
    public static List<CitationSource> merge(List<CitationSource> first, List<CitationSource> second) {
        List<CitationSource> merged = new ArrayList<>();
        for (CitationSource row : first == null ? List.<CitationSource>of() : first) {
            addIfNew(merged, row);
        }
        for (CitationSource row : second == null ? List.<CitationSource>of() : second) {
            addIfNew(merged, row);
        }
        return List.copyOf(merged);
    }

    /** 摘要为空或已存在时跳过 */
    private static void addIfNew(List<CitationSource> rows, CitationSource row) {
        if (row == null || row.snippet() == null || row.snippet().isBlank()) {
            return;
        }
        for (CitationSource existing : rows) {
            if (existing.snippet().equals(row.snippet())) {
                return;
            }
        }
        rows.add(row);
    }
}
