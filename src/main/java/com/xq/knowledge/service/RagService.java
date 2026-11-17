package com.xq.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.domain.entity.KbChunk;
import com.xq.knowledge.domain.entity.KbDocument;
import com.xq.knowledge.domain.vo.KbChunkPageVo;
import com.xq.knowledge.domain.vo.KbChunkVo;
import com.xq.knowledge.domain.vo.KbDocumentVo;
import com.xq.knowledge.domain.vo.OssVo;
import com.xq.knowledge.mapper.KbChunkMapper;
import com.xq.knowledge.mapper.KbDocumentMapper;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class RagService {

    private static final Set<String> SUFFIXES = Set.of(".txt", ".md", ".markdown", ".pdf", ".doc", ".docx", ".html", ".htm");
    private static final int CHUNK_SIZE = 300;
    private static final int CHUNK_OVERLAP = 50;

    private final KbDocumentMapper documentMapper;
    private final KbChunkMapper chunkMapper;
    private final OssService ossService;
    private final ObjectProvider<EmbeddingModel> embeddingModels;
    private final ObjectProvider<EmbeddingStore<TextSegment>> embeddingStores;
    private final ApacheTikaDocumentParser parser = new ApacheTikaDocumentParser();
    private final DocumentSplitter splitter = DocumentSplitters.recursive(CHUNK_SIZE, CHUNK_OVERLAP);

    public RagService(
            KbDocumentMapper documentMapper,
            KbChunkMapper chunkMapper,
            OssService ossService,
            ObjectProvider<EmbeddingModel> embeddingModels,
            ObjectProvider<EmbeddingStore<TextSegment>> embeddingStores
    ) {
        this.documentMapper = documentMapper;
        this.chunkMapper = chunkMapper;
        this.ossService = ossService;
        this.embeddingModels = embeddingModels;
        this.embeddingStores = embeddingStores;
    }

    public List<KbDocumentVo> list() {
        return documentMapper.selectList(Wrappers.<KbDocument>lambdaQuery().orderByDesc(KbDocument::getDocId))
                .stream()
                .map(this::toVo)
                .toList();
    }

    public KbDocumentVo upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择文件");
        }
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String suffix = suffix(originalName);
        if (!SUFFIXES.contains(suffix)) {
            throw new IllegalArgumentException("只支持 txt、md、pdf、doc、docx、html");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception exception) {
            throw new IllegalArgumentException("文件读取失败");
        }
        Document parsed = parse(bytes);
        List<String> texts = split(parsed);
        EmbeddingModel model = embeddingModels.getIfAvailable();
        if (model == null) {
            throw new IllegalStateException("请先配置向量模型");
        }
        OssVo stored = ossService.upload(file);
        KbDocument document = new KbDocument();
        document.setOssId(stored.ossId());
        document.setOriginalName(stored.originalName());
        document.setFileSuffix(stored.fileSuffix());
        document.setFileSize(stored.fileSize());
        document.setChunkCount(texts.size());
        document.setCreateBy(AuthContext.get().userName());
        document.setCreateTime(LocalDateTime.now());
        documentMapper.insert(document);
        try {
            ingest(model, parsed);
            LocalDateTime now = LocalDateTime.now();
            for (int i = 0; i < texts.size(); i++) {
                KbChunk chunk = new KbChunk();
                chunk.setDocId(document.getDocId());
                chunk.setChunkIndex(i);
                chunk.setContent(texts.get(i));
                chunk.setEmbeddingId("");
                chunk.setCreateTime(now);
                chunkMapper.insert(chunk);
            }
        } catch (RuntimeException exception) {
            rollback(document.getDocId(), stored.ossId());
            if (exception instanceof IllegalStateException illegalStateException) {
                throw illegalStateException;
            }
            throw new IllegalStateException(failureMessage(exception));
        }
        return toVo(document);
    }

    public KbChunkPageVo chunks(Long docId, String keyword) {
        KbDocument document = required(docId);
        String query = keyword == null ? "" : keyword.trim();
        List<KbChunkVo> chunks = chunkMapper.selectList(Wrappers.<KbChunk>lambdaQuery()
                        .eq(KbChunk::getDocId, docId)
                        .like(!query.isEmpty(), KbChunk::getContent, query)
                        .orderByAsc(KbChunk::getChunkIndex))
                .stream()
                .map(row -> new KbChunkVo(row.getChunkId(), row.getChunkIndex(), row.getContent()))
                .toList();
        return new KbChunkPageVo(document.getDocId(), document.getOriginalName(), document.getChunkCount(), chunks);
    }

    private void ingest(EmbeddingModel model, Document document) {
        EmbeddingStoreIngestor.builder()
                .embeddingStore(embeddingStores.getObject())
                .embeddingModel(model)
                .documentSplitter(splitter)
                .build()
                .ingest(document);
    }

    private void rollback(Long docId, Long ossId) {
        chunkMapper.delete(Wrappers.<KbChunk>lambdaQuery().eq(KbChunk::getDocId, docId));
        documentMapper.deleteById(docId);
        try {
            ossService.delete(ossId);
        } catch (RuntimeException ignored) {
            // 桶里的文件删除失败不掩盖向量写入失败。
        }
    }

    private Document parse(byte[] bytes) {
        try {
            return parser.parse(new ByteArrayInputStream(bytes));
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("无法读取文件内容");
        }
    }

    private List<String> split(Document document) {
        List<String> texts = splitter.split(document).stream()
                .map(TextSegment::text)
                .map(String::trim)
                .filter(text -> !text.isEmpty())
                .toList();
        if (texts.isEmpty()) {
            throw new IllegalArgumentException("文件里没有可切分的文字");
        }
        return texts;
    }

    private KbDocument required(Long docId) {
        KbDocument document = documentMapper.selectById(docId);
        if (document == null) {
            throw new IllegalArgumentException("文档不存在");
        }
        return document;
    }

    private KbDocumentVo toVo(KbDocument row) {
        return new KbDocumentVo(
                row.getDocId(),
                row.getOriginalName(),
                row.getFileSuffix(),
                row.getFileSize(),
                row.getChunkCount(),
                row.getCreateBy(),
                row.getCreateTime()
        );
    }

    private String failureMessage(RuntimeException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return "向量写入失败";
        }
        return "向量写入失败：" + message;
    }

    private String suffix(String originalName) {
        String name = originalName.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot).toLowerCase();
    }
}
