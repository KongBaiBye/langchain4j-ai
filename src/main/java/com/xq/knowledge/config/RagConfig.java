package com.xq.knowledge.config;

import com.xq.knowledge.utils.FigureMarkdown;
import com.xq.knowledge.rag.RetrievedFigureHolder;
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

/** RAG 检索与内容注入相关 Bean */
@Configuration
public class RagConfig {

    /** 从 Redis 向量库取最接近的 5 段资料，并记下资料里的图片 */
    @Bean
    public ContentRetriever contentRetriever(
            EmbeddingStore<TextSegment> embeddingStore,
            EmbeddingModel embeddingModel,
            RetrievedFigureHolder figureHolder) {
        ContentRetriever delegate = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(5)
                .minScore(0.7)
                .build();
        return query -> {
            List<Content> contents = delegate.retrieve(query);
            if (query.metadata() != null && query.metadata().chatMemoryId() != null) {
                figureHolder.remember(
                        query.metadata().chatMemoryId().toString(),
                        FigureMarkdown.fromContents(contents));
            }
            return contents;
        };
    }

    /** 把检索到的资料拼进用户消息 */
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
