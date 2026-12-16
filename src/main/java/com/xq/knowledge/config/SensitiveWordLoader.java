package com.xq.knowledge.config;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.xq.knowledge.domain.vo.DictDataVo;
import com.xq.knowledge.service.DictService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 启动后从字典加载词表并编进对应 AC：
 * sensitive_word → 输入护栏；output_sensitive_word → 输出敏感词护栏。
 * 后台改词后若要即时生效，需再调对应 matcher.rebuild。
 */
@Component
public class SensitiveWordLoader implements ApplicationRunner {

    private final DictService dictService;
    private final SensitiveWordMatcher sensitiveWordMatcher;
    private final SensitiveWordMatcher outputSensitiveWordMatcher;

    public SensitiveWordLoader(
            DictService dictService,
            SensitiveWordMatcher sensitiveWordMatcher,
            @Qualifier("outputSensitiveWordMatcher") SensitiveWordMatcher outputSensitiveWordMatcher) {
        this.dictService = dictService;
        this.sensitiveWordMatcher = sensitiveWordMatcher;
        this.outputSensitiveWordMatcher = outputSensitiveWordMatcher;
    }

    @Override
    public void run(ApplicationArguments args) {
        load("sensitive_word", sensitiveWordMatcher);
        load("output_sensitive_word", outputSensitiveWordMatcher);
    }

    private void load(String dictType, SensitiveWordMatcher matcher) {
        try {
            var page = dictService.listData(dictType, 1L, 10000L);
            List<DictDataVo> dictList = page.records();
            if (CollectionUtils.isEmpty(dictList)) {
                matcher.rebuild(Collections.emptyList());
                return;
            }
            List<String> words = dictList.stream()
                    .filter(item -> "0".equals(item.status()))
                    .map(DictDataVo::dictValue)
                    .filter(StringUtils::isNotBlank)
                    .distinct()
                    .toList();
            matcher.rebuild(words);
        } catch (Exception e) {
            matcher.rebuild(Collections.emptyList());
        }
    }
}
