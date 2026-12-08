package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.OperLogVo;

import java.io.Writer;

/** 操作日志查询 */
public interface OperLogService {

    /** 分页查询操作日志 */
    PageResult<OperLogVo> list(Long page, Long size, String title, String operName, Integer businessType, Integer status);

    /** 清空；beforeDays 为空清全部，否则清 N 天前 */
    void clear(Integer beforeDays);

    /** 导出 CSV（最多 1 万条） */
    void export(Writer writer) throws Exception;
}
