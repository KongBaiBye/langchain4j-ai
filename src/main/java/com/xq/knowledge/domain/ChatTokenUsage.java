package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 聊天 token 用量记录 */
@Getter
@Setter
@TableName("chat_token_usage")
public class ChatTokenUsage {

    /** 用量主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long usageId;
    /** 输入 token */
    private Integer inputTokens;
    /** 输出 token */
    private Integer outputTokens;
    /** 输入里命中缓存的 token，已包含在输入中 */
    private Integer cacheHitTokens;
    /** 本次合计 token */
    private Integer totalTokens;
    /** 记录时间 */
    private LocalDateTime createTime;
}
