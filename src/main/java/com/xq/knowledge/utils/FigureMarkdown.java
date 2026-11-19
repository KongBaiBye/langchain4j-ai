package com.xq.knowledge.utils;

import dev.langchain4j.rag.content.Content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 从检索资料中抽出 Markdown 图片。 */
public final class FigureMarkdown {

    /** 匹配 Markdown 图片语法并捕获 URL */
    private static final Pattern IMAGE = Pattern.compile("!\\[[^\\]]*\\]\\((https?://[^)\\s]+)\\)");

    /** 工具类禁止实例化 */
    private FigureMarkdown() {
    }

    /** 从多段资料里按出现顺序去重抽出图片 Markdown */
    public static List<String> fromContents(List<Content> contents) {
        if (contents == null || contents.isEmpty()) {
            return List.of();
        }
        Map<String, String> byUrl = new LinkedHashMap<>();
        for (Content content : contents) {
            if (content == null || content.textSegment() == null) {
                continue;
            }
            collect(content.textSegment().text(), byUrl);
        }
        return List.copyOf(byUrl.values());
    }

    /** 抽出正文里还没出现过的图片，拼成可追加的 Markdown 块 */
    public static String unusedBlock(List<String> figures, String answer) {
        if (figures == null || figures.isEmpty()) {
            return "";
        }
        String text = answer == null ? "" : answer;
        List<String> missing = new ArrayList<>();
        for (String figure : figures) {
            String url = urlOf(figure);
            if (url == null || text.contains(url)) {
                continue;
            }
            missing.add(figure);
        }
        if (missing.isEmpty()) {
            return "";
        }
        return "\n\n" + String.join("\n\n", missing);
    }

    /** 把正文中的图片按 URL 去重写入映射 */
    private static void collect(String text, Map<String, String> byUrl) {
        if (text == null || text.isBlank()) {
            return;
        }
        Matcher matcher = IMAGE.matcher(text);
        while (matcher.find()) {
            byUrl.putIfAbsent(matcher.group(1), matcher.group());
        }
    }

    /** 从单条图片 Markdown 中取出 URL */
    private static String urlOf(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return null;
        }
        Matcher matcher = IMAGE.matcher(markdown);
        return matcher.find() ? matcher.group(1) : null;
    }
}
