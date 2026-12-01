package com.xq.knowledge.config;

import org.springframework.stereotype.Component;
import toolgood.words.StringSearch;

import java.util.List;

/**
 * 敏感词匹配器。内部用 toolgood-words 的 {@link StringSearch}（Aho-Corasick / AC 自动机）：
 * 词库编成 Trie + 失败指针后，一次扫描文本即可匹配全部词，不必对每个词做 contains。
 * 词库变更时调用 {@link #rebuild}；请求路径只调用 {@link #contains}。
 */
@Component
public class SensitiveWordMatcher {

    /** 当前生效的 AC；volatile 保证 rebuild 换表后读侧立刻可见。 */
    private volatile StringSearch search = new StringSearch();

    /**
     * 用新词表重建 AC。先建好再整体替换引用，避免请求中途读到半成品。
     * 词来源是字典 sensitive_word，不由本类查库。
     */
    public void rebuild(List<String> words) {
        StringSearch next = new StringSearch();
        next.SetKeywords(words.stream()
                .filter(w -> w != null && !w.isBlank())
                .toList());
        this.search = next;
    }

    /** 判断文本是否命中词库中任一敏感词。 */
    public boolean contains(String text) {
        return text != null && search.ContainsAny(text);
    }
}
