package com.xq.knowledge.tools;

import com.xq.knowledge.config.RagConfig;
import com.xq.knowledge.rag.RetrievedFigureHolder;
import com.xq.knowledge.service.ConfigService;
import com.xq.knowledge.utils.FigureMarkdown;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Metadata;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;

/** 供模型按需调用的知识库检索工具。 */
@Component
@RequiredArgsConstructor
public class KnowledgeSearchTools {

    private final ObjectProvider<EmbeddingModel> embeddingModels;
    private final ObjectProvider<EmbeddingStore<TextSegment>> embeddingStores;
    private final ConfigService configService;
    private final RetrievedFigureHolder figureHolder;

    @Tool("""
            查询企业知识库，返回相关资料片段供你参考。
            仅在回答需要内部文档、产品说明、规范或业务知识时调用；寒暄、闲聊、与知识库无关的问题不要调用。
            可用关键词改写用户问题后再查。
            """)
    public String searchKnowledge(
            @ToolMemoryId String memoryId,
            @P("检索用的查询语句，提炼用户问题中的关键信息") String query
    ) {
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
            body.append("资料").append(i + 1).append("：\n").append(segment.trim());
        }
        return body.isEmpty() ? "未检索到相关资料" : body.toString();
    }
}
