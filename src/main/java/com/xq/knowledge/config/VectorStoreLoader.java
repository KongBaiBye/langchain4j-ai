package com.xq.knowledge.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.KbChunk;
import com.xq.knowledge.mapper.KbChunkMapper;
import com.xq.knowledge.utils.EmbeddingVectors;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
     * 应用启动后，把 MySQL 里已经算好的切片向量装进 Redis 向量库，不再请求向量模型。
     * 库里缺向量、但 Redis 里还有同一段正文时，先把 Redis 的向量补回数据库。
     * 维度和当前配置不一致的向量会清空，这段资料要重新上传后才能再被检索到。
     */
@Slf4j
@Component
@RequiredArgsConstructor
public class VectorStoreLoader implements ApplicationRunner {

    /** Redis 中向量条目的键前缀 */
    private static final String KEY_PREFIX = "embedding:";

    private final KbChunkMapper chunkMapper;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final StringRedisTemplate redisTemplate;

    @Value("${langchain4j.community.redis.dimension}")
    private int dimension;

    /**
     * 按文档和切片顺序读出全部切片。
     * 有向量且维度正确的写入 Redis；库侧齐全时只删 Redis 里多出来的 id，再写入/刷新，避免先全清造成检索空窗。
     * 只要有切片因为没有向量被跳过，就不删 Redis 多余项，避免把还没补齐的数据删掉。
     */
    @Override
    public void run(ApplicationArguments args) {
        List<KbChunk> chunks = chunkMapper.selectList(Wrappers.<KbChunk>lambdaQuery()
                .select(KbChunk::getChunkId, KbChunk::getDocId, KbChunk::getChunkIndex,
                        KbChunk::getContent, KbChunk::getEmbeddingId, KbChunk::getEmbedding)
                .orderByAsc(KbChunk::getDocId)
                .orderByAsc(KbChunk::getChunkIndex));
        Map<String, ArrayDeque<StoredVector>> cached = indexRedis(chunks);
        List<String> ids = new ArrayList<>();
        List<Embedding> embeddings = new ArrayList<>();
        List<TextSegment> segments = new ArrayList<>();
        int filled = 0;
        int skipped = 0;
        int mismatched = 0;
        for (KbChunk chunk : chunks) {
            if (chunk.getContent() == null || chunk.getContent().isBlank()) {
                continue;
            }
            String vectorJson = chunk.getEmbedding();
            String id = chunk.getEmbeddingId();
            if (vectorJson == null || vectorJson.isBlank()) {
                StoredVector stored = take(cached, chunk.getContent());
                if (stored == null) {
                    skipped++;
                    continue;
                }
                vectorJson = stored.vectorJson();
                id = stored.id();
                chunkMapper.update(null, Wrappers.<KbChunk>lambdaUpdate()
                        .set(KbChunk::getEmbedding, vectorJson)
                        .set(KbChunk::getEmbeddingId, id)
                        .eq(KbChunk::getChunkId, chunk.getChunkId()));
                filled++;
            }
            if (EmbeddingVectors.dimension(vectorJson) != dimension) {
                chunkMapper.update(null, Wrappers.<KbChunk>lambdaUpdate()
                        .set(KbChunk::getEmbedding, null)
                        .eq(KbChunk::getChunkId, chunk.getChunkId()));
                mismatched++;
                skipped++;
                continue;
            }
            if (id == null || id.isBlank()) {
                id = UUID.randomUUID().toString();
                chunkMapper.update(null, Wrappers.<KbChunk>lambdaUpdate()
                        .set(KbChunk::getEmbeddingId, id)
                        .eq(KbChunk::getChunkId, chunk.getChunkId()));
            }
            ids.add(id);
            embeddings.add(EmbeddingVectors.decode(vectorJson));
            segments.add(TextSegment.from(chunk.getContent()));
        }
        if (skipped == 0) {
            removeOrphans(ids);
        }
        if (!ids.isEmpty()) {
            embeddingStore.addAll(ids, embeddings, segments);
        }
        log.info("已从数据库加载 {} 段向量到 Redis", ids.size());
        if (filled > 0) {
            log.info("已把 Redis 里已有的 {} 段向量补写进数据库", filled);
        }
        if (mismatched > 0) {
            log.warn("有 {} 段向量维度不是 {}，已清空，请重新上传文档", mismatched, dimension);
        }
        if (skipped > 0) {
            log.warn("有 {} 段切片没有向量，未写入 Redis", skipped);
        }
    }

    /** 删掉 Redis 里有、当前库加载结果里没有的向量 id */
    private void removeOrphans(List<String> desiredIds) {
        Set<String> desired = new HashSet<>(desiredIds);
        List<String> orphans = new ArrayList<>();
        for (String id : scanEmbeddingIds()) {
            if (!desired.contains(id)) {
                orphans.add(id);
            }
        }
        if (!orphans.isEmpty()) {
            embeddingStore.removeAll(orphans);
            log.info("已删除 Redis 中多余的 {} 段向量", orphans.size());
        }
    }

    /** 扫描 embedding: 前缀，收集向量编号 */
    private List<String> scanEmbeddingIds() {
        List<String> ids = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions().match(KEY_PREFIX + "*").count(200).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                if (key.length() > KEY_PREFIX.length()) {
                    ids.add(key.substring(KEY_PREFIX.length()));
                }
            }
        }
        return ids;
    }

    /**
     * 数据库里每段正文都已有向量时直接返回空表，不再扫描 Redis。
     * 有缺口时才按 embedding: 前缀扫描，用正文对上已经算好的向量编号和 JSON。
     */
    private Map<String, ArrayDeque<StoredVector>> indexRedis(List<KbChunk> chunks) {
        boolean missing = chunks.stream().anyMatch(chunk ->
                chunk.getContent() != null
                        && !chunk.getContent().isBlank()
                        && (chunk.getEmbedding() == null || chunk.getEmbedding().isBlank()));
        Map<String, ArrayDeque<StoredVector>> cached = new HashMap<>();
        if (!missing) {
            return cached;
        }
        ScanOptions options = ScanOptions.scanOptions().match(KEY_PREFIX + "*").count(200).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                String text = jsonGet(key, "text");
                String vector = jsonGet(key, "vector");
                if (text == null || vector == null || text.isBlank() || vector.isBlank()) {
                    continue;
                }
                String body = unwrapText(text).trim();
                if (body.isEmpty() || key.length() <= KEY_PREFIX.length()) {
                    continue;
                }
                cached.computeIfAbsent(body, ignored -> new ArrayDeque<>())
                        .add(new StoredVector(key.substring(KEY_PREFIX.length()), vector));
            }
        }
        return cached;
    }

    /**
     * 同一段正文在 Redis 里可能有多条。按正文取一条后从队列删掉，避免后面的切片又匹配到同一条。
     */
    private StoredVector take(Map<String, ArrayDeque<StoredVector>> cached, String content) {
        ArrayDeque<StoredVector> queue = cached.get(content.trim());
        if (queue == null || queue.isEmpty()) {
            return null;
        }
        return queue.removeFirst();
    }

    /** 用 RedisJSON 读取指定路径上的字段值 */
    private String jsonGet(String key, String path) {
        byte[] raw = redisTemplate.execute((RedisCallback<byte[]>) connection -> readJson(connection, key, path));
        if (raw == null || raw.length == 0) {
            return null;
        }
        return new String(raw, StandardCharsets.UTF_8);
    }

    /** 执行 JSON.GET，把返回值统一成字节数组 */
    private byte[] readJson(RedisConnection connection, String key, String path) {
        Object value = connection.commands().execute(
                "JSON.GET",
                key.getBytes(StandardCharsets.UTF_8),
                path.getBytes(StandardCharsets.UTF_8));
        if (value instanceof byte[] bytes) {
            return bytes;
        }
        if (value instanceof String text) {
            return text.getBytes(StandardCharsets.UTF_8);
        }
        return null;
    }

    /** RedisJSON 的 text 字段是带引号的 JSON 字符串 */
    private String unwrapText(String raw) {
        String text = raw.trim();
        if (text.length() >= 2 && text.charAt(0) == '"') {
            try {
                return EmbeddingVectors.decodeText(text);
            } catch (IllegalStateException ignored) {
                return text;
            }
        }
        return text;
    }

    /** Redis 里已有的一条向量：去掉 embedding: 前缀后的编号，以及 vector 字段的 JSON */
    private record StoredVector(String id, String vectorJson) {
    }
}
