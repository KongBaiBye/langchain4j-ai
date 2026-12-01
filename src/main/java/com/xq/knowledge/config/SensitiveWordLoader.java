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

/**
 * 应用启动完成后，从字典类型 sensitive_word 拉取启用词，编进 AC（{@link SensitiveWordMatcher}）。
 * 只负责启动时加载；后台改词后若要生效，需另外调用 matcher.rebuild。
 */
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
            // status = "0" 表示启用；dictValue 才是真正用来匹配的词
            List<String> sensitiveWords = dictList.stream()
                    .filter(item -> "0".equals(item.status()))
                    .map(DictDataVo::dictValue)
                    .filter(StringUtils::isNotBlank)
                    .distinct()
                    .toList();
            matcher.rebuild(sensitiveWords);
        } catch (Exception e) {
            // 启动加载失败时先空词库，避免拖垮整个应用启动
            matcher.rebuild(Collections.emptyList());
        }
    }
}
