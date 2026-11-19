package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

/** 待人工解答登记视图 */
public record ChatFollowUpVo(
        /**
         * 登记主键
         */
        Long followUpId,
        /**
         * 来源会话
         */
        String memoryId,
        /**
         * 联系人姓名
         */
        String contactName,
        /**
         * 手机号
         */
        String phone,
        /**
         * 未能解决的问题
         */
        String question,
        /**
         * 处理状态：0 未解决，1 已解决
         */
        String status,
        /**
         * 登记时间
         */
        LocalDateTime createTime
) {
}
