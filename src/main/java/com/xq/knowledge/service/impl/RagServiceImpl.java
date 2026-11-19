package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.DocumentEmbeddedImages;
import com.xq.knowledge.service.OssService;
import com.xq.knowledge.service.PptxSlides;
import com.xq.knowledge.service.RagService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.domain.KbChunk;
import com.xq.knowledge.domain.KbChunkImage;
import com.xq.knowledge.domain.KbDocument;
import com.xq.knowledge.domain.KbDocumentImage;
import com.xq.knowledge.domain.SysOss;
import com.xq.knowledge.domain.vo.KbChunkPageVo;
import com.xq.knowledge.domain.vo.KbChunkVo;
import com.xq.knowledge.domain.vo.KbDocumentVo;
import com.xq.knowledge.domain.vo.OssVo;
import com.xq.knowledge.mapper.KbChunkImageMapper;
import com.xq.knowledge.mapper.KbChunkMapper;
import com.xq.knowledge.mapper.KbDocumentImageMapper;
import com.xq.knowledge.mapper.KbDocumentMapper;
import com.xq.knowledge.mapper.SysOssMapper;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RagServiceImpl implements RagService {

    private static final Set<String> SUFFIXES = Set.of(
            ".txt", ".md", ".markdown", ".pdf", ".doc", ".docx", ".ppt", ".pptx", ".html", ".htm");
    private static final int CHUNK_SIZE = 300;
    private static final int CHUNK_OVERLAP = 50;
    private static final long REMOVE_MENU_ID = 25L;
    private static final long ADMIN_ROLE_ID = 1L;
    /** Tika 抽 PPT/DOC 时留下的嵌入图文件名，不参与向量化 */
    private static final Pattern MEDIA_FILE_NAME = Pattern.compile(
            "(?i)^(?:image|picture|media|img|pic|slide|对象|图片)\\d*\\.(?:png|jpe?g|gif|bmp|emf|wmf|svg|tiff?|bin)$");
    /** 正文里的图N引用 */
    private static final Pattern FIGURE_REF = Pattern.compile("图(\\d+)");

    private final KbDocumentMapper documentMapper;
    private final KbChunkMapper chunkMapper;
    private final KbDocumentImageMapper documentImageMapper;
    private final KbChunkImageMapper chunkImageMapper;
    private final SysOssMapper ossMapper;
    private final OssService ossService;
    private final ObjectProvider<EmbeddingModel> embeddingModels;
    private final ObjectProvider<EmbeddingStore<TextSegment>> embeddingStores;
    private final JdbcTemplate jdbc;
    private final ApacheTikaDocumentParser parser = new ApacheTikaDocumentParser();
    private final DocumentSplitter splitter = DocumentSplitters.recursive(CHUNK_SIZE, CHUNK_OVERLAP);

    /** 补上文档删除菜单权限，并确保嵌入图表存在 */
    @PostConstruct
    void ensureRemoveMenu() {
        jdbc.execute("""
                create table if not exists kb_document_image (
                    image_id bigint not null comment '嵌入图主键',
                    doc_id bigint not null comment '知识库文档主键',
                    oss_id bigint not null comment '对象存储文件主键',
                    image_index int not null comment '抽取序号，从1开始',
                    original_name varchar(255) not null comment '原始文件名',
                    create_time datetime default null comment '创建时间',
                    primary key (image_id),
                    key idx_kb_document_image_doc (doc_id, image_index),
                    key idx_kb_document_image_oss (oss_id)
                ) engine=innodb comment='知识库文档嵌入图'
                """);
        jdbc.execute("""
                create table if not exists kb_chunk_image (
                    id bigint not null comment '关联主键',
                    chunk_id bigint not null comment '切片主键',
                    image_id bigint not null comment '嵌入图主键',
                    image_index int not null comment '图序号，对应正文中的图N',
                    primary key (id),
                    unique key uk_kb_chunk_image (chunk_id, image_id),
                    key idx_kb_chunk_image_image (image_id)
                ) engine=innodb comment='知识库切片与嵌入图关联'
                """);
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
        EmbeddingModel model = embeddingModels.getIfAvailable();
        if (model == null) {
            throw new IllegalStateException("请先配置向量模型");
        }
        boolean pptx = ".pptx".equals(suffix);
        List<PptxSlides.Slide> slides = pptx ? PptxSlides.parse(bytes) : List.of();
        List<String> texts = pptx ? List.of() : split(parse(bytes));
        if (pptx && slides.isEmpty()) {
            throw new IllegalArgumentException("文件里没有可切分的文字");
        }
        OssVo stored = ossService.upload(bytes, originalName, file.getContentType());
        KbDocument document = new KbDocument();
        document.setOssId(stored.ossId());
        document.setOriginalName(stored.originalName());
        document.setFileSuffix(stored.fileSuffix());
        document.setFileSize(stored.fileSize());
        document.setChunkCount(pptx ? slides.size() : texts.size());
        document.setCreateBy(AuthContext.get() == null ? null : AuthContext.get().userName());
        document.setCreateTime(LocalDateTime.now());
        documentMapper.insert(document);
        try {
            if (pptx) {
                int chunkCount = ingestPptx(model, document.getDocId(), document.getOriginalName(), slides);
                if (chunkCount != slides.size()) {
                    document.setChunkCount(chunkCount);
                    documentMapper.updateById(document);
                }
            } else {
                saveEmbeddedImages(document.getDocId(), document.getOriginalName(), bytes, suffix);
                ingest(model, document.getDocId(), texts);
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
        deleteChunks(docId);
        deleteEmbeddedImages(docId);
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

    /** PPTX 按页入库：每页一段，只挂这一页上的图片 */
    private int ingestPptx(EmbeddingModel model, Long docId, String documentName, List<PptxSlides.Slide> slides) {
        List<String> texts = new ArrayList<>();
        List<List<FigureImage>> pageFigures = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        int imageIndex = 1;
        for (PptxSlides.Slide slide : slides) {
            StringBuilder content = new StringBuilder();
            if (slide.text() != null && !slide.text().isBlank()) {
                content.append(slide.text().trim());
            }
            List<FigureImage> figures = new ArrayList<>();
            for (DocumentEmbeddedImages.EmbeddedImage image : slide.images()) {
                String imageName = embeddedImageName(documentName, imageIndex, image.suffix());
                OssVo stored = ossService.upload(image.content(), imageName, image.contentType());
                KbDocumentImage row = new KbDocumentImage();
                row.setDocId(docId);
                row.setOssId(stored.ossId());
                row.setImageIndex(imageIndex++);
                row.setOriginalName(stored.originalName());
                row.setCreateTime(now);
                documentImageMapper.insert(row);
                String label = "第" + slide.number() + "页";
                if (!content.isEmpty()) {
                    content.append("\n\n");
                }
                content.append("![").append(label).append("](").append(stored.url()).append(")");
                figures.add(new FigureImage(row.getImageId(), row.getImageIndex(), stored.url()));
            }
            String pageText = content.toString().trim();
            if (pageText.isEmpty()) {
                continue;
            }
            texts.add(pageText);
            pageFigures.add(figures);
        }
        if (texts.isEmpty()) {
            throw new IllegalArgumentException("文件里没有可切分的文字");
        }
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
        for (int i = 0; i < texts.size(); i++) {
            KbChunk chunk = new KbChunk();
            chunk.setDocId(docId);
            chunk.setChunkIndex(i);
            chunk.setContent(texts.get(i));
            chunk.setEmbeddingId(ids.get(i));
            chunk.setEmbedding(EmbeddingVectors.encode(vectors.get(i)));
            chunk.setCreateTime(now);
            chunkMapper.insert(chunk);
            for (FigureImage figure : pageFigures.get(i)) {
                KbChunkImage row = new KbChunkImage();
                row.setChunkId(chunk.getChunkId());
                row.setImageId(figure.imageId());
                row.setImageIndex(figure.imageIndex());
                chunkImageMapper.insert(row);
            }
        }
        return texts.size();
    }

    /** 切段、把图N关联到图片 URL，再向量化写入 Redis 和数据库 */
    private void ingest(EmbeddingModel model, Long docId, List<String> texts) {
        Map<Integer, FigureImage> figures = documentFigures(docId);
        List<String> linked = texts.stream().map(text -> linkFigures(text, figures)).toList();
        EmbeddingStore<TextSegment> store = embeddingStores.getObject();
        List<TextSegment> segments = linked.stream().map(TextSegment::from).toList();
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
        for (int i = 0; i < linked.size(); i++) {
            String content = linked.get(i);
            KbChunk chunk = new KbChunk();
            chunk.setDocId(docId);
            chunk.setChunkIndex(i);
            chunk.setContent(content);
            chunk.setEmbeddingId(ids.get(i));
            chunk.setEmbedding(EmbeddingVectors.encode(vectors.get(i)));
            chunk.setCreateTime(now);
            chunkMapper.insert(chunk);
            saveChunkFigures(chunk.getChunkId(), content, figures);
        }
    }

    /** 读取文档嵌入图，并按图序号映射到访问地址 */
    private Map<Integer, FigureImage> documentFigures(Long docId) {
        List<KbDocumentImage> images = documentImageMapper.selectList(Wrappers.<KbDocumentImage>lambdaQuery()
                .eq(KbDocumentImage::getDocId, docId)
                .orderByAsc(KbDocumentImage::getImageIndex));
        if (images.isEmpty()) {
            return Map.of();
        }
        Set<Long> ossIds = images.stream().map(KbDocumentImage::getOssId).collect(Collectors.toSet());
        Map<Long, String> urls = new HashMap<>();
        for (SysOss oss : ossMapper.selectBatchIds(ossIds)) {
            if (oss.getUrl() != null && !oss.getUrl().isBlank()) {
                urls.put(oss.getOssId(), oss.getUrl());
            }
        }
        Map<Integer, FigureImage> figures = new LinkedHashMap<>();
        for (KbDocumentImage image : images) {
            String url = urls.get(image.getOssId());
            if (url == null || url.isBlank()) {
                continue;
            }
            figures.put(image.getImageIndex(), new FigureImage(image.getImageId(), image.getImageIndex(), url));
        }
        return figures;
    }

    /** 把正文里的图N替换成带 Markdown 图片地址的写法 */
    private String linkFigures(String text, Map<Integer, FigureImage> figures) {
        if (text == null || text.isBlank() || figures.isEmpty()) {
            return text;
        }
        Matcher matcher = FIGURE_REF.matcher(text);
        StringBuilder rewritten = new StringBuilder();
        Set<Integer> linked = new HashSet<>();
        while (matcher.find()) {
            int index = Integer.parseInt(matcher.group(1));
            FigureImage figure = figures.get(index);
            String replacement = matcher.group();
            if (figure != null && linked.add(index)) {
                replacement = matcher.group() + " ![" + matcher.group() + "](" + figure.url() + ")";
            }
            matcher.appendReplacement(rewritten, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(rewritten);
        return rewritten.toString();
    }

    /** 按切片正文中的图N写入关联表 */
    private void saveChunkFigures(Long chunkId, String content, Map<Integer, FigureImage> figures) {
        if (chunkId == null || content == null || figures.isEmpty()) {
            return;
        }
        Matcher matcher = FIGURE_REF.matcher(content);
        Set<Integer> linked = new HashSet<>();
        while (matcher.find()) {
            int index = Integer.parseInt(matcher.group(1));
            FigureImage figure = figures.get(index);
            if (figure == null || !linked.add(index)) {
                continue;
            }
            KbChunkImage row = new KbChunkImage();
            row.setChunkId(chunkId);
            row.setImageId(figure.imageId());
            row.setImageIndex(figure.imageIndex());
            chunkImageMapper.insert(row);
        }
    }

    /** 删掉文档下的切片、切片图关联 */
    private void deleteChunks(Long docId) {
        List<KbChunk> chunks = chunkMapper.selectList(Wrappers.<KbChunk>lambdaQuery()
                .select(KbChunk::getChunkId)
                .eq(KbChunk::getDocId, docId));
        List<Long> chunkIds = chunks.stream().map(KbChunk::getChunkId).toList();
        if (!chunkIds.isEmpty()) {
            chunkImageMapper.delete(Wrappers.<KbChunkImage>lambdaQuery().in(KbChunkImage::getChunkId, chunkIds));
        }
        chunkMapper.delete(Wrappers.<KbChunk>lambdaQuery().eq(KbChunk::getDocId, docId));
    }

    /** 抽出嵌入图，写入对象存储并记到文档下 */
    private void saveEmbeddedImages(Long docId, String documentName, byte[] bytes, String suffix) {
        List<DocumentEmbeddedImages.EmbeddedImage> images = DocumentEmbeddedImages.extract(bytes, suffix);
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < images.size(); i++) {
            DocumentEmbeddedImages.EmbeddedImage image = images.get(i);
            int imageIndex = i + 1;
            String imageName = embeddedImageName(documentName, imageIndex, image.suffix());
            OssVo stored = ossService.upload(image.content(), imageName, image.contentType());
            KbDocumentImage row = new KbDocumentImage();
            row.setDocId(docId);
            row.setOssId(stored.ossId());
            row.setImageIndex(imageIndex);
            row.setOriginalName(stored.originalName());
            row.setCreateTime(now);
            documentImageMapper.insert(row);
        }
    }

    /** 嵌入图显示名：文档名-image序号.后缀 */
    private String embeddedImageName(String documentName, int imageIndex, String imageSuffix) {
        String base = baseName(documentName);
        if (base.isBlank()) {
            base = "知识库";
        }
        String ext = imageSuffix == null ? "" : imageSuffix.trim().toLowerCase();
        if (!ext.isEmpty() && !ext.startsWith(".")) {
            ext = "." + ext;
        }
        return base + "-image" + imageIndex + ext;
    }

    /** 去掉路径和后缀，只保留文档主名 */
    private String baseName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "";
        }
        String name = originalName.replace('\\', '/').trim();
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            name = name.substring(0, dot);
        }
        name = name.replaceAll("[\\\\/:*?\"<>|]+", "_").trim();
        if (name.length() > 180) {
            name = name.substring(0, 180);
        }
        return name;
    }

    /** 删掉文档下的嵌入图记录和桶文件 */
    private void deleteEmbeddedImages(Long docId) {
        List<KbDocumentImage> images = documentImageMapper.selectList(Wrappers.<KbDocumentImage>lambdaQuery()
                .eq(KbDocumentImage::getDocId, docId));
        documentImageMapper.delete(Wrappers.<KbDocumentImage>lambdaQuery().eq(KbDocumentImage::getDocId, docId));
        for (KbDocumentImage image : images) {
            try {
                ossService.delete(image.getOssId());
            } catch (RuntimeException ignored) {
                // 单张嵌入图删失败不打断整篇文档清理。
            }
        }
    }

    /** 向量化失败时删掉文档记录、嵌入图和桶中的文件 */
    private void rollback(Long docId, Long ossId) {
        deleteChunks(docId);
        deleteEmbeddedImages(docId);
        documentMapper.deleteById(docId);
        try {
            ossService.delete(ossId);
        } catch (RuntimeException ignored) {
            // 桶里的文件删除失败不掩盖向量写入失败。
        }
    }

    private record FigureImage(Long imageId, Integer imageIndex, String url) {
    }

    /** 从文件字节中提取文字，并去掉嵌入图文件名噪声 */
    private Document parse(byte[] bytes) {
        try {
            Document parsed = parser.parse(new ByteArrayInputStream(bytes));
            String cleaned = stripMediaFileNames(parsed.text());
            if (cleaned.isBlank()) {
                throw new IllegalArgumentException("文件里没有可切分的文字");
            }
            return Document.from(cleaned, parsed.metadata());
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("无法读取文件内容");
        }
    }

    /** 按固定长度切出非空切片，并丢掉纯图片名片段 */
    private List<String> split(Document document) {
        List<String> texts = splitter.split(document).stream()
                .map(TextSegment::text)
                .map(this::stripMediaFileNames)
                .filter(text -> !text.isEmpty())
                .toList();
        if (texts.isEmpty()) {
            throw new IllegalArgumentException("文件里没有可切分的文字");
        }
        return texts;
    }

    /** 去掉仅由嵌入图文件名构成的行 */
    private String stripMediaFileNames(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return Arrays.stream(text.split("\\R"))
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .filter(line -> !MEDIA_FILE_NAME.matcher(line).matches())
                .collect(Collectors.joining("\n"))
                .trim();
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
