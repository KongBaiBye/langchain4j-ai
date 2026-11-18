package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.OssService;
import com.xq.knowledge.service.RagService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.domain.KbChunk;
import com.xq.knowledge.domain.KbDocument;
import com.xq.knowledge.domain.vo.KbChunkPageVo;
import com.xq.knowledge.domain.vo.KbChunkVo;
import com.xq.knowledge.domain.vo.KbDocumentVo;
import com.xq.knowledge.domain.vo.OssVo;
import com.xq.knowledge.mapper.KbChunkMapper;
import com.xq.knowledge.mapper.KbDocumentMapper;
import com.xq.knowledge.config.EmbeddingVectors;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RagServiceImpl implements RagService {

    private static final Set<String> SUFFIXES = Set.of(
            ".txt", ".md", ".markdown", ".pdf", ".doc", ".docx", ".ppt", ".pptx", ".html", ".htm");
    private static final int CHUNK_SIZE = 300;
    private static final int CHUNK_OVERLAP = 50;
    private static final long REMOVE_MENU_ID = 25L;
    private static final long ADMIN_ROLE_ID = 1L;

    private final KbDocumentMapper documentMapper;
    private final KbChunkMapper chunkMapper;
    private final OssService ossService;
    private final ObjectProvider<EmbeddingModel> embeddingModels;
    private final ObjectProvider<EmbeddingStore<TextSegment>> embeddingStores;
    private final JdbcTemplate jdbc;
    private final ApacheTikaDocumentParser parser = new ApacheTikaDocumentParser();
    private final DocumentSplitter splitter = DocumentSplitters.recursive(CHUNK_SIZE, CHUNK_OVERLAP);

    /** 补上文档删除菜单权限 */
    @PostConstruct
    void ensureRemoveMenu() {
        jdbc.update("""
                insert ignore into sys_menu
                (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms)
                values (?, '文档删除', 21, 3, '', null, 'F', '0', '0', 'rag:document:remove')
                """, REMOVE_MENU_ID);
        jdbc.update("insert ignore into sys_role_menu (role_id, menu_id) values (?, ?)", ADMIN_ROLE_ID, REMOVE_MENU_ID);
    }

    /** 查询知识库文档 */
    public List<KbDocumentVo> list() {
        return documentMapper.selectList(Wrappers.<KbDocument>lambdaQuery().orderByDesc(KbDocument::getDocId))
                .stream()
                .map(this::toVo)
                .toList();
    }

    /** 上传文件、写入对象存储并完成向量化 */
    public KbDocumentVo upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择文件");
        }
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String suffix = suffix(originalName);
        if (!SUFFIXES.contains(suffix)) {
            throw new IllegalArgumentException("只支持 txt、md、pdf、doc、docx、ppt、pptx、html");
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
            ingest(model, document.getDocId(), texts);
        } catch (RuntimeException exception) {
            rollback(document.getDocId(), stored.ossId());
            if (exception instanceof IllegalStateException illegalStateException) {
                throw illegalStateException;
            }
            throw new IllegalStateException(failureMessage(exception));
        }
        return toVo(document);
    }

    /** 删除文档、切片、向量库记录和对象存储文件 */
    @Override
    public void delete(Long docId) {
        KbDocument document = required(docId);
        List<KbChunk> chunks = chunkMapper.selectList(Wrappers.<KbChunk>lambdaQuery()
                .select(KbChunk::getEmbeddingId)
                .eq(KbChunk::getDocId, docId));
        List<String> embeddingIds = chunks.stream()
                .map(KbChunk::getEmbeddingId)
                .filter(id -> id != null && !id.isBlank())
                .distinct()
                .toList();
        if (!embeddingIds.isEmpty()) {
            embeddingStores.getObject().removeAll(embeddingIds);
        }
        chunkMapper.delete(Wrappers.<KbChunk>lambdaQuery().eq(KbChunk::getDocId, docId));
        documentMapper.deleteById(docId);
        try {
            ossService.delete(document.getOssId());
        } catch (RuntimeException ignored) {
            // 桶文件删失败不回滚已清掉的向量和库记录。
        }
    }

    /** 查询文档切片，可按正文搜索 */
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

    /** 切段、向量化，并同时写入 Redis 和数据库 */
    private void ingest(EmbeddingModel model, Long docId, List<String> texts) {
        EmbeddingStore<TextSegment> store = embeddingStores.getObject();
        List<TextSegment> segments = texts.stream().map(TextSegment::from).toList();
        List<Embedding> vectors = model.embedAll(segments).content();
        if (vectors == null || vectors.size() != segments.size()) {
            throw new IllegalStateException("向量数量和切片数量不一致");
        }
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < segments.size(); i++) {
            ids.add(UUID.randomUUID().toString());
        }
        store.addAll(ids, vectors, segments);
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < texts.size(); i++) {
            KbChunk chunk = new KbChunk();
            chunk.setDocId(docId);
            chunk.setChunkIndex(i);
            chunk.setContent(texts.get(i));
            chunk.setEmbeddingId(ids.get(i));
            chunk.setEmbedding(EmbeddingVectors.encode(vectors.get(i)));
            chunk.setCreateTime(now);
            chunkMapper.insert(chunk);
        }
    }

    /** 向量化失败时删掉文档记录和桶中的文件 */
    private void rollback(Long docId, Long ossId) {
        chunkMapper.delete(Wrappers.<KbChunk>lambdaQuery().eq(KbChunk::getDocId, docId));
        documentMapper.deleteById(docId);
        try {
            ossService.delete(ossId);
        } catch (RuntimeException ignored) {
            // 桶里的文件删除失败不掩盖向量写入失败。
        }
    }

    /** 从文件字节中提取文字 */
    private Document parse(byte[] bytes) {
        try {
            return parser.parse(new ByteArrayInputStream(bytes));
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("无法读取文件内容");
        }
    }

    /** 按固定长度切出非空切片 */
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

    /** 按主键读取知识库文档 */
    private KbDocument required(Long docId) {
        KbDocument document = documentMapper.selectById(docId);
        if (document == null) {
            throw new IllegalArgumentException("文档不存在");
        }
        return document;
    }

    /** 转成文档列表项 */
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

    /** 整理向量写入失败的提示 */
    private String failureMessage(RuntimeException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return "向量写入失败";
        }
        return "向量写入失败：" + message;
    }

    /** 取出小写文件后缀，含点 */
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
