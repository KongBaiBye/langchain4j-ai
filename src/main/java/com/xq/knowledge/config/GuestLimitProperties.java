package com.xq.knowledge.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 游客客服限流默认值。
 * 运行时优先读参数设置表；表里没有键时才用这里的默认值。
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
