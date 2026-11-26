package com.xq.knowledge.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 游客客服限流次数。
 * shortcut: 次数先写在配置里，数据字典做好后改成读字典。
 */
@Data
@Component
@ConfigurationProperties(prefix = "knowledge.guest-limit")
public class GuestLimitProperties {

    /** 同一 IP 每分钟最多提问次数 */
    private int chatPerMinute = 10;

    /** 同一 IP 每天最多提问次数 */
    private int chatPerDay = 200;

    /** 同一手机号每天最多登记人工跟进次数（仅游客会话） */
    private int followUpPerPhonePerDay = 5;

    /** 同一 IP 每天最多登记人工跟进次数（仅游客会话） */
    private int followUpPerIpPerDay = 10;
}
