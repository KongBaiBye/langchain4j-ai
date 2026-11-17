package com.xq.knowledge.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.KbChunk;
import com.xq.knowledge.mapper.KbChunkMapper;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class VectorStoreLoader implements ApplicationRunner {

    private final KbChunkMapper chunkMapper;
    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    @Value("${langchain4j.open-ai.embedding-model.max-segments-per-batch:20}")
    private int batchSize;

    /** 启动时用数据库里的切片重写当前向量库 */
    @Override
    public void run(ApplicationArguments args) {
        List<KbChunk> chunks = chunkMapper.selectList(Wrappers.<KbChunk>lambdaQuery()
                .orderByAsc(KbChunk::getDocId)
                .orderByAsc(KbChunk::getChunkIndex));
        List<TextSegment> segments = new ArrayList<>();
        List<Embedding> embeddings = new ArrayList<>();
        int size = Math.max(batchSize, 1);
        for (int start = 0; start < chunks.size(); start += size) {
            List<TextSegment> batch = chunks.subList(start, Math.min(start + size, chunks.size())).stream()
                    .map(KbChunk::getContent)
                    .filter(text -> text != null && !text.isBlank())
                    .map(TextSegment::from)
                    .toList();
            if (batch.isEmpty()) {
                continue;
            }
            List<Embedding> vectors = embeddingModel.embedAll(batch).content();
            if (vectors == null || vectors.size() != batch.size()) {
                throw new IllegalStateException("向量数量和切片数量不一致");
            }
            segments.addAll(batch);
            embeddings.addAll(vectors);
        }
        embeddingStore.removeAll();
        if (!segments.isEmpty()) {
            embeddingStore.addAll(embeddings, segments);
        }
        log.info("已把 {} 段资料写入向量库", segments.size());
    }
}
