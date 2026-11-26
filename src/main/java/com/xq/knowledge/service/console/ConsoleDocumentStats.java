package com.xq.knowledge.service.console;

import com.xq.knowledge.domain.KbDocument;
import com.xq.knowledge.domain.vo.ConsoleDocumentVo;
import com.xq.knowledge.domain.vo.ConsoleTypeVo;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 控制台文档类型汇总与排行。 */
@Component
public class ConsoleDocumentStats {

    /** 按文件后缀汇总当前知识库文档 */
    public List<ConsoleTypeVo> types(List<KbDocument> documents) {
        Map<String, Long> counts = new HashMap<>();
        for (KbDocument document : documents) {
            counts.merge(documentType(document), 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(entry -> new ConsoleTypeVo(entry.getKey(), entry.getValue()))
                .toList();
    }

    /** 切片量最多的 6 篇当前文档 */
    public List<ConsoleDocumentVo> ranking(List<KbDocument> documents) {
        return documents.stream()
                .sorted(Comparator.comparingLong(ConsoleDocumentStats::chunkCount).reversed()
                        .thenComparing(document -> document.getOriginalName() == null ? "" : document.getOriginalName()))
                .limit(6)
                .map(document -> new ConsoleDocumentVo(
                        document.getOriginalName() == null || document.getOriginalName().isBlank()
                                ? "未命名文档" : document.getOriginalName(),
                        documentType(document),
                        number(document.getFileSize()),
                        chunkCount(document)))
                .toList();
    }

    private static String documentType(KbDocument document) {
        String suffix = document.getFileSuffix();
        if (suffix == null || suffix.isBlank()) {
            return "未标注";
        }
        String normalized = suffix.trim();
        return normalized.startsWith(".") ? normalized.substring(1).toUpperCase(Locale.ROOT)
                : normalized.toUpperCase(Locale.ROOT);
    }

    private static long chunkCount(KbDocument document) {
        return document.getChunkCount() == null ? 0L : Math.max(document.getChunkCount(), 0);
    }

    private static long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}
