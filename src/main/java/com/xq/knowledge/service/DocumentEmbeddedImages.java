package com.xq.knowledge.service;

import org.springframework.http.MediaType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** 从 Office 开放格式文件中抽出可展示的嵌入图。 */
public final class DocumentEmbeddedImages {

    /** 支持抽出的图片后缀集合 */
    private static final Set<String> IMAGE_SUFFIXES = Set.of(
            ".png", ".jpg", ".jpeg", ".gif", ".bmp", ".webp", ".tif", ".tiff");
    /** 匹配 word/ppt 下 media 目录中的条目路径 */
    private static final Pattern MEDIA_PATH = Pattern.compile(
            "(?i)^(word|ppt)/media/([^/]+)$");
    /** 从文件名末尾数字提取排序序号 */
    private static final Pattern INDEX_IN_NAME = Pattern.compile("(\\d+)(?=\\.[^.]+$)");

    /** 工具类禁止实例化 */
    private DocumentEmbeddedImages() {
    }

    /** 按文件后缀抽出嵌入图；不支持的格式返回空列表。 */
    public static List<EmbeddedImage> extract(byte[] bytes, String suffix) {
        if (bytes == null || bytes.length == 0 || suffix == null) {
            return List.of();
        }
        String lower = suffix.toLowerCase(Locale.ROOT);
        if (!".docx".equals(lower)) {
            return List.of();
        }
        List<EmbeddedImage> images = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                Matcher matcher = MEDIA_PATH.matcher(entry.getName().replace('\\', '/'));
                if (!matcher.matches() || !"word".equalsIgnoreCase(matcher.group(1))) {
                    continue;
                }
                String fileName = matcher.group(2);
                String imageSuffix = suffixOf(fileName);
                if (!IMAGE_SUFFIXES.contains(imageSuffix)) {
                    continue;
                }
                byte[] content = readAll(zip);
                if (content.length == 0) {
                    continue;
                }
                images.add(new EmbeddedImage(fileName, imageSuffix, contentType(imageSuffix), content));
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("无法读取文件中的图片");
        }
        images.sort(Comparator
                .comparingInt(DocumentEmbeddedImages::sortIndex)
                .thenComparing(EmbeddedImage::originalName, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(images);
    }

    /** 按文件名中的数字决定排序位置 */
    private static int sortIndex(EmbeddedImage image) {
        Matcher matcher = INDEX_IN_NAME.matcher(image.originalName());
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return Integer.MAX_VALUE;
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

    /** 一张抽出的嵌入图及其元数据。 */
    public record EmbeddedImage(String originalName, String suffix, String contentType, byte[] content) {
    }
}
