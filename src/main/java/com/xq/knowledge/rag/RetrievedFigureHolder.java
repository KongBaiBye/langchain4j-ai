package com.xq.knowledge.rag;

import com.xq.knowledge.utils.FigureMarkdown;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** 暂存本轮检索命中的图片 Markdown，按会话编号关联。 */
@Component
public class RetrievedFigureHolder {

    private final ConcurrentHashMap<String, List<String>> figures = new ConcurrentHashMap<>();

    /** 记下本轮检索到的图片 */
    public void remember(String memoryId, List<String> markdown) {
        if (memoryId == null || memoryId.isBlank()) {
            return;
        }
        if (markdown == null || markdown.isEmpty()) {
            figures.remove(memoryId);
            return;
        }
        figures.put(memoryId, List.copyOf(markdown));
    }

    /** 取出回答里还没有的图片 Markdown，并清掉本轮缓存 */
    public String takeUnusedMarkdown(String memoryId, String answer) {
        if (memoryId == null || memoryId.isBlank()) {
            return "";
        }
        List<String> markdown = figures.remove(memoryId);
        return FigureMarkdown.unusedBlock(markdown, answer);
    }

    /** 清掉本轮缓存 */
    public void clear(String memoryId) {
        if (memoryId != null && !memoryId.isBlank()) {
            figures.remove(memoryId);
        }
    }
}
