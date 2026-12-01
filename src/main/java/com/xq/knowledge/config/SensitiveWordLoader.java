package com.xq.knowledge.config;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.xq.knowledge.domain.vo.DictDataVo;
import com.xq.knowledge.service.DictService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SensitiveWordLoader implements ApplicationRunner {

    private final DictService dictService;
    private final SensitiveWordMatcher matcher;

    @Override
    public void run(ApplicationArguments args) {
        try {
            // PageResult / DictDataVo 都是 record：用 records()、dictValue()、status()，不要 getXxx
            var page = dictService.listData("sensitive_word", 1L, 10000L);
            List<DictDataVo> dictList = page.records();

            if (CollectionUtils.isEmpty(dictList)) {
                matcher.rebuild(Collections.emptyList());
                return;
            }
            List<String> sensitiveWords = dictList.stream()
                    .filter(item -> "0".equals(item.status()))
                    .map(DictDataVo::dictValue)
                    .filter(StringUtils::isNotBlank)
                    .distinct()
                    .toList();
            matcher.rebuild(sensitiveWords);
        } catch (Exception e) {
            matcher.rebuild(Collections.emptyList());
        }
    }
}
