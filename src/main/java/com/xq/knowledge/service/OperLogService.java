package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.OperLogVo;

/** 操作日志查询 */
public interface OperLogService {

    /** 分页查询操作日志 */
    PageResult<OperLogVo> list(Long page, Long size, String title, String operName, Integer businessType, Integer status);
}
