package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.LoginLogVo;

import java.io.Writer;

/** 登录日志 */
public interface LoginLogService {

    /** 记录一次登录或退出 */
    void record(String userName, String nickName, boolean success, String message);

    /** 分页查询登录日志 */
    PageResult<LoginLogVo> list(Long page, Long size, String userName, String nickName, String status, String deviceType);

    /** 清空；beforeDays 为空清全部，否则清 N 天前 */
    void clear(Integer beforeDays);

    /** 导出 CSV（最多 1 万条） */
    void export(Writer writer) throws Exception;
}
