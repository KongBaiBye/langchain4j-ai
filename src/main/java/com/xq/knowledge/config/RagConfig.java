package com.xq.knowledge.config;

import com.xq.knowledge.utils.FigureMarkdown;
import com.xq.knowledge.rag.RetrievedFigureHolder;
import com.xq.knowledge.service.ConfigService;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.injector.DefaultContentInjector;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 知识库检索。提问先变成向量，从 Redis 取出相近资料，再拼进用户消息交给模型。
 * StreamAssistant 通过 retrievalAugmentor 这个 Bean 名字接入。
 */
@Configuration
public class RagConfig {

    public static final String KEY_MAX_RESULTS = "rag.max-results";
    public static final String KEY_MIN_SCORE = "rag.min-score";
    public static final String KEY_CHUNK_SIZE = "rag.chunk-size";
    public static final String KEY_CHUNK_OVERLAP = "rag.chunk-overlap";

    /**
     * 在 Redis 向量库里取资料；条数与相似度阈值读参数设置（缺省 3 / 0.85）。
     * 命中资料里的 Markdown 图片按会话编号记到 RetrievedFigureHolder，
     * 回答结束后把模型没带上的图片补回给用户。
     */
    @Bean
    public ContentRetriever contentRetriever(
            EmbeddingStore<TextSegment> embeddingStore,
            EmbeddingModel embeddingModel,
            RetrievedFigureHolder figureHolder,
            ConfigService configService) {
        return query -> {
            int maxResults = Math.max(1, configService.intValue(KEY_MAX_RESULTS, 3));
            double minScore = configService.doubleValue(KEY_MIN_SCORE, 0.85);
            ContentRetriever delegate = EmbeddingStoreContentRetriever.builder()
                    .embeddingStore(embeddingStore)
                    .embeddingModel(embeddingModel)
                    .maxResults(maxResults)
                    .minScore(minScore)
                    .build();
            List<Content> contents = delegate.retrieve(query);
            if (query.metadata() != null && query.metadata().chatMemoryId() != null) {
                figureHolder.remember(
                        query.metadata().chatMemoryId().toString(),
                        FigureMarkdown.fromContents(contents));
            }
            return contents;
        };
    }

    /**
     * 把检索结果拼到用户原话后面，格式是：原话、空行、「请根据以下资料回答：」、资料正文。
     * 这句分隔文案和 ChatMemoryText 里的标记一致，展示和统计提问时会把资料裁掉，只留用户原话。
     */
    @Bean
    public RetrievalAugmentor retrievalAugmentor(ContentRetriever contentRetriever) {
        return DefaultRetrievalAugmentor.builder()
                .contentRetriever(contentRetriever)
                .contentInjector(DefaultContentInjector.builder()
                        .promptTemplate(PromptTemplate.from("{{userMessage}}\n\n请根据以下资料回答：\n{{contents}}"))
                        .build())
                .build();
    }
}
