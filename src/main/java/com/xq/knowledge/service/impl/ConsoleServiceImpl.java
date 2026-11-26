package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.ChatFollowUp;
import com.xq.knowledge.domain.ChatSession;
import com.xq.knowledge.domain.KbChunk;
import com.xq.knowledge.domain.KbDocument;
import com.xq.knowledge.domain.SysOss;
import com.xq.knowledge.domain.SysUser;
import com.xq.knowledge.domain.vo.ConsoleOverviewVo;
import com.xq.knowledge.mapper.ChatFollowUpMapper;
import com.xq.knowledge.mapper.ChatSessionMapper;
import com.xq.knowledge.mapper.KbChunkMapper;
import com.xq.knowledge.mapper.KbDocumentMapper;
import com.xq.knowledge.mapper.SysOssMapper;
import com.xq.knowledge.mapper.SysUserMapper;
import com.xq.knowledge.service.ChatTokenUsageService;
import com.xq.knowledge.service.ConsoleService;
import com.xq.knowledge.service.console.ConsoleDocumentStats;
import com.xq.knowledge.service.console.ConsoleQuestionStats;
import com.xq.knowledge.service.console.ConsoleTokenStats;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 控制台概览数据。 */
@Service
@RequiredArgsConstructor
public class ConsoleServiceImpl implements ConsoleService {

    private final KbChunkMapper chunkMapper;
    private final KbDocumentMapper documentMapper;
    private final ChatSessionMapper sessionMapper;
    private final ChatFollowUpMapper followUpMapper;
    private final SysOssMapper ossMapper;
    private final SysUserMapper userMapper;
    private final ChatTokenUsageService chatTokenUsageService;
    private final ConsoleTokenStats tokenStats;
    private final ConsoleDocumentStats documentStats;
    private final ConsoleQuestionStats questionStats;

    /** 汇总知识库、会话和从现在起记下的 token */
    @Override
    public ConsoleOverviewVo overview() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        List<KbDocument> documents = documentMapper.selectList(Wrappers.<KbDocument>lambdaQuery()
                .select(KbDocument::getOriginalName, KbDocument::getFileSuffix,
                        KbDocument::getFileSize, KbDocument::getChunkCount));
        ConsoleTokenStats.Parts tokens = tokenStats.parts();
        return new ConsoleOverviewVo(
                now,
                count(chunkMapper.selectCount(Wrappers.<KbChunk>lambdaQuery())),
                count(sessionMapper.selectCount(Wrappers.<ChatSession>lambdaQuery()
                        .ge(ChatSession::getUpdateTime, today.atStartOfDay()))),
                chatTokenUsageService.total(),
                documents.size(),
                count(ossMapper.selectCount(Wrappers.<SysOss>lambdaQuery())),
                fileBytes(),
                count(userMapper.selectCount(Wrappers.<SysUser>lambdaQuery())),
                count(sessionMapper.selectCount(Wrappers.<ChatSession>lambdaQuery())),
                questionStats.total(),
                count(followUpMapper.selectCount(Wrappers.<ChatFollowUp>lambdaQuery()
                        .eq(ChatFollowUp::getStatus, "0"))),
                count(followUpMapper.selectCount(Wrappers.<ChatFollowUp>lambdaQuery()
                        .eq(ChatFollowUp::getStatus, "0")
                        .ge(ChatFollowUp::getCreateTime, today.atStartOfDay()))),
                tokens.input(),
                tokens.output(),
                tokens.cacheHit(),
                tokens.todayTotal(),
                tokens.todayInput(),
                tokens.todayOutput(),
                tokens.todayCacheHit(),
                tokens.weekTotal(),
                tokens.weekInput(),
                tokens.weekOutput(),
                tokens.weekCacheHit(),
                tokens.monthTotal(),
                tokens.monthInput(),
                tokens.monthOutput(),
                tokens.monthCacheHit(),
                tokenStats.recentDays(today),
                documentStats.types(documents),
                documentStats.ranking(documents)
        );
    }

    private long fileBytes() {
        List<Object> rows = ossMapper.selectObjs(Wrappers.<SysOss>query().select("ifnull(sum(file_size), 0)"));
        if (rows == null || rows.isEmpty() || rows.get(0) == null) {
            return 0;
        }
        return ((Number) rows.get(0)).longValue();
    }

    private static long count(Long value) {
        return value == null ? 0 : value;
    }
}
