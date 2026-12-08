package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.common.Pages;
import com.xq.knowledge.domain.SysOperLog;
import com.xq.knowledge.domain.vo.OperLogVo;
import com.xq.knowledge.mapper.SysOperLogMapper;
import com.xq.knowledge.service.OperLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** 操作日志查询 */
@Service
@RequiredArgsConstructor
public class OperLogServiceImpl implements OperLogService {

    private final SysOperLogMapper operLogMapper;

    @Override
    public PageResult<OperLogVo> list(
            Long page, Long size, String title, String operName, Integer businessType, Integer status
    ) {
        String keyword = title == null ? null : title.trim();
        Page<SysOperLog> result = operLogMapper.selectPage(
                Pages.of(page, size),
                Wrappers.<SysOperLog>lambdaQuery()
                        .and(StringUtils.hasText(keyword), q -> q
                                .like(SysOperLog::getTitle, keyword)
                                .or()
                                .like(SysOperLog::getOperPerms, keyword))
                        .like(StringUtils.hasText(operName), SysOperLog::getOperName, operName == null ? null : operName.trim())
                        .eq(businessType != null, SysOperLog::getBusinessType, businessType)
                        .eq(status != null, SysOperLog::getStatus, status)
                        .orderByDesc(SysOperLog::getOperId));
        return PageResult.of(result, row -> new OperLogVo(
                row.getOperId(),
                row.getTitle(),
                row.getOperPerms(),
                row.getBusinessType(),
                row.getMethod(),
                row.getRequestMethod(),
                row.getOperUrl(),
                row.getOperIp(),
                row.getOperName(),
                row.getOperParam(),
                row.getJsonResult(),
                row.getStatus(),
                row.getErrorMsg(),
                row.getOperTime(),
                row.getCostTime()));
    }
}
