package com.xq.knowledge.service;

import org.springframework.http.MediaType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** 按 PPTX 每一页抽出正文和该页上的图片。 */
public final class PptxSlides {

    /** 支持抽出的图片后缀集合 */
    private static final Set<String> IMAGE_SUFFIXES = Set.of(
            ".png", ".jpg", ".jpeg", ".gif", ".bmp", ".webp", ".tif", ".tiff");
    /** 匹配幻灯片 XML 路径并捕获页码 */
    private static final Pattern SLIDE_PATH = Pattern.compile("(?i)^ppt/slides/slide(\\d+)\\.xml$");
    /** 匹配幻灯片正文文本节点 */
    private static final Pattern TEXT_NODE = Pattern.compile("(?is)<a:t[^>]*>(.*?)</a:t>");
    /** 匹配图片引用的关系 Id */
    private static final Pattern BLIP_EMBED = Pattern.compile("(?is)<a:blip[^>]*r:embed=\"([^\"]+)\"");
    /** 匹配关系条目（Id 在前、Target 在后） */
    private static final Pattern RELATIONSHIP = Pattern.compile(
            "(?is)<Relationship[^>]*\\bId=\"([^\"]+)\"[^>]*\\bTarget=\"([^\"]+)\"[^>]*/?>");
    /** 匹配关系条目（Target 在前、Id 在后） */
    private static final Pattern RELATIONSHIP_ALT = Pattern.compile(
            "(?is)<Relationship[^>]*\\bTarget=\"([^\"]+)\"[^>]*\\bId=\"([^\"]+)\"[^>]*/?>");

    /** 工具类禁止实例化 */
    private PptxSlides() {
    }

    /** 按页码顺序解析每一页；没有正文也没有图的页会跳过。 */
    public static List<Slide> parse(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return List.of();
        }
        Map<String, byte[]> entries = readEntries(bytes);
        List<SlideRef> refs = entries.keySet().stream()
                .map(PptxSlides::slideRef)
                .filter(ref -> ref != null)
                .sorted(Comparator.comparingInt(SlideRef::number))
                .toList();
        List<Slide> slides = new ArrayList<>();
        for (SlideRef ref : refs) {
            String xml = text(entries.get(ref.path()));
            String body = extractText(xml);
            List<DocumentEmbeddedImages.EmbeddedImage> images = extractImages(entries, ref, xml);
            if (body.isBlank() && images.isEmpty()) {
                continue;
            }
            slides.add(new Slide(ref.number(), body, images));
        }
        return List.copyOf(slides);
    }

    /** 把 PPTX zip 中的全部条目读入内存 */
    private static Map<String, byte[]> readEntries(byte[] bytes) {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName().replace('\\', '/');
                entries.put(name, readAll(zip));
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("无法读取 PPT 文件");
        }
        return entries;
    }

    /** 若路径是幻灯片 XML 则解析为页引用，否则返回空 */
    private static SlideRef slideRef(String path) {
        Matcher matcher = SLIDE_PATH.matcher(path);
        if (!matcher.matches()) {
            return null;
        }
        return new SlideRef(Integer.parseInt(matcher.group(1)), path);
    }

    /** 从幻灯片 XML 中抽出正文文本 */
    private static String extractText(String xml) {
        if (xml == null || xml.isBlank()) {
            return "";
        }
        Matcher matcher = TEXT_NODE.matcher(xml);
        StringBuilder text = new StringBuilder();
        while (matcher.find()) {
            String part = unescape(matcher.group(1)).trim();
            if (part.isEmpty()) {
                continue;
            }
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append(part);
        }
        return text.toString().trim();
    }

    /** 按关系表抽出本页引用的嵌入图 */
    private static List<DocumentEmbeddedImages.EmbeddedImage> extractImages(
            Map<String, byte[]> entries,
            SlideRef slide,
            String xml) {
        Map<String, String> rels = relationships(entries, slide.number());
        LinkedHashSet<String> mediaPaths = new LinkedHashSet<>();
        Matcher matcher = BLIP_EMBED.matcher(xml == null ? "" : xml);
        while (matcher.find()) {
            String target = rels.get(matcher.group(1));
            if (target == null || target.isBlank()) {
                continue;
            }
            String mediaPath = resolveMediaPath(target);
            if (mediaPath != null) {
                mediaPaths.add(mediaPath);
            }
        }
        if (mediaPaths.isEmpty()) {
            for (String target : rels.values()) {
                String mediaPath = resolveMediaPath(target);
                if (mediaPath != null) {
                    mediaPaths.add(mediaPath);
                }
            }
        }
        List<DocumentEmbeddedImages.EmbeddedImage> images = new ArrayList<>();
        for (String mediaPath : mediaPaths) {
            byte[] content = entries.get(mediaPath);
            if (content == null || content.length == 0) {
                continue;
            }
            String fileName = mediaPath.substring(mediaPath.lastIndexOf('/') + 1);
            String suffix = suffixOf(fileName);
            if (!IMAGE_SUFFIXES.contains(suffix)) {
                continue;
            }
            images.add(new DocumentEmbeddedImages.EmbeddedImage(
                    fileName, suffix, contentType(suffix), content));
        }
        return List.copyOf(images);
    }

    /** 读取指定页的关系表，映射 Id 到 Target */
    private static Map<String, String> relationships(Map<String, byte[]> entries, int slideNumber) {
        String path = "ppt/slides/_rels/slide" + slideNumber + ".xml.rels";
        String xml = text(entries.get(path));
        Map<String, String> rels = new LinkedHashMap<>();
        if (xml.isBlank()) {
            return rels;
        }
        Matcher matcher = RELATIONSHIP.matcher(xml);
        while (matcher.find()) {
            rels.put(matcher.group(1), matcher.group(2));
        }
        Matcher alt = RELATIONSHIP_ALT.matcher(xml);
        while (alt.find()) {
            rels.putIfAbsent(alt.group(2), alt.group(1));
        }
        return rels;
    }

    /** 把关系 Target 解析为 ppt/media 下的图片路径 */
    private static String resolveMediaPath(String target) {
        if (target == null || target.isBlank()) {
            return null;
        }
        String normalized = target.replace('\\', '/');
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        String resolved = Path.of("ppt/slides").resolve(normalized).normalize().toString().replace('\\', '/');
        if (!resolved.startsWith("ppt/media/")) {
            int media = resolved.toLowerCase(Locale.ROOT).indexOf("ppt/media/");
            if (media >= 0) {
                resolved = resolved.substring(media);
            } else {
                return null;
            }
        }
        String suffix = suffixOf(resolved);
        if (!IMAGE_SUFFIXES.contains(suffix)) {
            return null;
        }
        return resolved;
    }

    /** 把字节按 UTF-8 转成文本 */
    private static String text(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** 还原 XML 常见实体转义 */
    private static String unescape(String value) {
        return value
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&amp;", "&");
    }

    /** 取出文件名的小写后缀（含点） */
    private static String suffixOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot).toLowerCase(Locale.ROOT);
    }

    /** 按后缀映射 HTTP 图片 Content-Type */
    private static String contentType(String suffix) {
        return switch (suffix) {
            case ".png" -> MediaType.IMAGE_PNG_VALUE;
            case ".jpg", ".jpeg" -> MediaType.IMAGE_JPEG_VALUE;
            case ".gif" -> MediaType.IMAGE_GIF_VALUE;
            case ".bmp" -> "image/bmp";
            case ".webp" -> "image/webp";
            case ".tif", ".tiff" -> "image/tiff";
            default -> MediaType.APPLICATION_OCTET_STREAM_VALUE;
        };
    }

    /** 把输入流读成字节数组 */
    private static byte[] readAll(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        input.transferTo(output);
        return output.toByteArray();
    }

    /** 一页幻灯片的页码、正文与嵌入图。 */
    public record Slide(int number, String text, List<DocumentEmbeddedImages.EmbeddedImage> images) {
    }

    /** 幻灯片 XML 在包内的页码与路径。 */
    private record SlideRef(int number, String path) {
    }
}
