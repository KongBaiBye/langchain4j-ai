package com.xq.knowledge.tools;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.config.RagConfig;
import com.xq.knowledge.domain.KbChunk;
import com.xq.knowledge.domain.KbDocument;
import com.xq.knowledge.mapper.KbChunkMapper;
import com.xq.knowledge.mapper.KbDocumentMapper;
import com.xq.knowledge.rag.CitationSource;
import com.xq.knowledge.rag.RetrievedFigureHolder;
import com.xq.knowledge.rag.RetrievedSourceHolder;
import com.xq.knowledge.service.ConfigService;
import com.xq.knowledge.utils.FigureMarkdown;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.ContentMetadata;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Metadata;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 供模型按需调用的知识库检索工具。 */
@Component
@RequiredArgsConstructor
public class KnowledgeSearchTools {

    /** 来源摘要最大字符数 */
    private static final int SNIPPET_LIMIT = 160;

    private final ObjectProvider<EmbeddingModel> embeddingModels;
    private final ObjectProvider<EmbeddingStore<TextSegment>> embeddingStores;
    private final ConfigService configService;
    private final RetrievedFigureHolder figureHolder;
    private final RetrievedSourceHolder sourceHolder;
    private final KbChunkMapper chunkMapper;
    private final KbDocumentMapper documentMapper;

    /** 向量检索知识库，并把命中片段留给回答末尾的「来源」展示 */
    @Tool("""
            查询企业知识库，返回相关资料片段供你参考。
            仅在回答需要内部文档、产品说明、规范或业务知识时调用；寒暄、闲聊、与知识库无关的问题不要调用。
            可用关键词改写用户问题后再查。
            """)
    public String searchKnowledge(@ToolMemoryId String memoryId, @P("检索用的查询语句，提炼用户问题中的关键信息") String query) {
        String text = query == null ? "" : query.trim();
        if (text.isEmpty()) {
            return "未提供检索语句";
        }
        EmbeddingModel embeddingModel = embeddingModels.getIfAvailable();
        EmbeddingStore<TextSegment> embeddingStore = embeddingStores.getIfAvailable();
        if (embeddingModel == null || embeddingStore == null) {
            return "知识库检索暂不可用";
        }
        int maxResults = Math.max(1, configService.intValue(RagConfig.KEY_MAX_RESULTS, 3));
        double minScore = configService.doubleValue(RagConfig.KEY_MIN_SCORE, 0.85);
        ContentRetriever retriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(maxResults)
                .minScore(minScore)
                .build();
        List<Content> contents = retriever.retrieve(Query.from(
                text,
                Metadata.from(UserMessage.from(text), memoryId, List.of())));
        figureHolder.remember(memoryId, FigureMarkdown.fromContents(contents));
        List<CitationSource> citations = toCitations(contents);
        sourceHolder.remember(memoryId, citations);
        if (contents.isEmpty()) {
            return "未检索到相关资料";
        }
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < contents.size(); i++) {
            Content content = contents.get(i);
            if (content == null || content.textSegment() == null) {
                continue;
            }
            String segment = content.textSegment().text();
            if (segment == null || segment.isBlank()) {
                continue;
            }
            if (!body.isEmpty()) {
                body.append("\n\n---\n\n");
            }
            String title = i < citations.size() ? citations.get(i).title() : "知识库";
            body.append("资料").append(i + 1).append("（").append(title).append("）：\n").append(segment.trim());
        }
        return body.isEmpty() ? "未检索到相关资料" : body.toString();
    }

    /** 把检索结果转成带来源标题的摘要列表 */
    private List<CitationSource> toCitations(List<Content> contents) {
        if (contents == null || contents.isEmpty()) {
            return List.of();
        }
        Set<String> embeddingIds = new HashSet<>();
        for (Content content : contents) {
            String id = embeddingIdOf(content);
            if (id != null) {
                embeddingIds.add(id);
            }
        }
        Map<String, String> titles = titlesByEmbeddingId(embeddingIds);
        List<CitationSource> rows = new ArrayList<>();
        for (Content content : contents) {
            if (content == null || content.textSegment() == null) {
                continue;
            }
            String segment = content.textSegment().text();
            if (segment == null || segment.isBlank()) {
                continue;
            }
            String title = titles.getOrDefault(embeddingIdOf(content), "知识库资料");
            rows.add(new CitationSource(title, snippetOf(segment)));
        }
        return rows;
    }

    /** 用向量编号反查文档原始文件名 */
    private Map<String, String> titlesByEmbeddingId(Set<String> embeddingIds) {
        if (embeddingIds.isEmpty()) {
            return Map.of();
        }
        List<KbChunk> chunks = chunkMapper.selectList(Wrappers.<KbChunk>lambdaQuery()
                .select(KbChunk::getEmbeddingId, KbChunk::getDocId)
                .in(KbChunk::getEmbeddingId, embeddingIds));
        if (chunks.isEmpty()) {
            return Map.of();
        }
        Set<Long> docIds = new HashSet<>();
        for (KbChunk chunk : chunks) {
            if (chunk.getDocId() != null) {
                docIds.add(chunk.getDocId());
            }
        }
        Map<Long, String> docNames = new HashMap<>();
        if (!docIds.isEmpty()) {
            for (KbDocument document : documentMapper.selectBatchIds(docIds)) {
                if (document.getOriginalName() != null && !document.getOriginalName().isBlank()) {
                    docNames.put(document.getDocId(), document.getOriginalName());
                }
            }
        }
        Map<String, String> titles = new HashMap<>();
        for (KbChunk chunk : chunks) {
            if (chunk.getEmbeddingId() == null) {
                continue;
            }
            titles.put(chunk.getEmbeddingId(), docNames.getOrDefault(chunk.getDocId(), "知识库资料"));
        }
        return titles;
    }

    /** 从检索元数据取出向量编号 */
    private static String embeddingIdOf(Content content) {
        if (content == null || content.metadata() == null) {
            return null;
        }
        Object value = content.metadata().get(ContentMetadata.EMBEDDING_ID);
        if (value == null) {
            return null;
        }
        String id = String.valueOf(value).trim();
        return id.isEmpty() ? null : id;
    }

    /** 去掉图片 Markdown 后截成短摘要 */
    private static String snippetOf(String text) {
        String plain = text
                .replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (plain.length() <= SNIPPET_LIMIT) {
            return plain;
        }
        return plain.substring(0, SNIPPET_LIMIT) + "…";
    }
}
