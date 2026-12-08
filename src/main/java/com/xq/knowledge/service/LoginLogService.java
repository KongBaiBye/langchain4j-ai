package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.LoginLogVo;

/** 登录日志 */
public interface LoginLogService {

    /** 记录一次登录或退出 */
    void record(String userName, String nickName, boolean success, String message);

    /** 分页查询登录日志 */
    PageResult<LoginLogVo> list(Long page, Long size, String userName, String nickName, String status, String deviceType);
}
