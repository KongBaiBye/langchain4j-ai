package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

/** 登录日志视图 */
public record LoginLogVo(
        Long infoId,
        String userName,
        String nickName,
        String ipaddr,
        String deviceType,
        String status,
        String msg,
        LocalDateTime loginTime
) {
}
