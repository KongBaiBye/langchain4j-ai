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

import java.io.Writer;
import java.time.LocalDateTime;
import java.util.List;

/** 操作日志查询 */
@Service
@RequiredArgsConstructor
public class OperLogServiceImpl implements OperLogService {

    private final SysOperLogMapper operLogMapper;

    /** 分页条件查询操作日志 */
    @Override
    public PageResult<OperLogVo> list(Long page, Long size, String title, String operName, Integer businessType, Integer status) {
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
        return PageResult.of(result, this::toVo);
    }

    /** 清空操作日志；beforeDays 为空清全部 */
    @Override
    public void clear(Integer beforeDays) {
        if (beforeDays == null) {
            operLogMapper.delete(Wrappers.lambdaQuery());
            return;
        }
        if (beforeDays < 0) {
            throw new IllegalArgumentException("天数不能为负");
        }
        operLogMapper.delete(Wrappers.<SysOperLog>lambdaQuery()
                .lt(SysOperLog::getOperTime, LocalDateTime.now().minusDays(beforeDays)));
    }

    /** 导出最近最多 1 万条操作日志为 CSV */
    @Override
    public void export(Writer writer) throws Exception {
        writer.write('\ufeff');
        writer.write("模块,权限,操作人,方法,URL,IP,状态,耗时ms,时间,参数,返回\n");
        List<SysOperLog> rows = operLogMapper.selectList(
                Wrappers.<SysOperLog>lambdaQuery().orderByDesc(SysOperLog::getOperId).last("limit 10000"));
        for (SysOperLog row : rows) {
            writer.write(csv(
                    row.getTitle(),
                    row.getOperPerms(),
                    row.getOperName(),
                    row.getRequestMethod(),
                    row.getOperUrl(),
                    row.getOperIp(),
                    row.getStatus() != null && row.getStatus() == 0 ? "成功" : "失败",
                    row.getCostTime() == null ? "" : String.valueOf(row.getCostTime()),
                    row.getOperTime() == null ? "" : row.getOperTime().toString(),
                    row.getOperParam(),
                    row.getJsonResult()));
            writer.write('\n');
        }
        writer.flush();
    }

    /** 实体转列表 VO */
    private OperLogVo toVo(SysOperLog row) {
        return new OperLogVo(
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
                row.getCostTime());
    }

    /** CSV 字段转义 */
    private static String csv(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String value = values[i] == null ? "" : values[i];
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                sb.append('"').append(value.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(value);
            }
        }
        return sb.toString();
    }
}
