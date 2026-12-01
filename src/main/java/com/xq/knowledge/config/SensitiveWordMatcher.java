package com.xq.knowledge.config;

import org.springframework.stereotype.Component;
import toolgood.words.StringSearch;

import java.util.List;

@Component
public class SensitiveWordMatcher {

    private volatile StringSearch search = new StringSearch();

    public void rebuild(List<String> words) {
        StringSearch next = new StringSearch();
        next.SetKeywords(words.stream()
                .filter(w -> w != null && !w.isBlank())
                .toList());
        this.search = next; // 整表替换，请求侧只读引用
    }

    public boolean contains(String text) {
        return text != null && search.ContainsAny(text);
    }
}