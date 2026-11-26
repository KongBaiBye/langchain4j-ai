package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 聊天会话 */
@Getter
@Setter
@TableName("chat_session")
public class ChatSession {

    /** 会话编号，同时作为对话记忆编号 */
    @TableId(type = IdType.INPUT)
    private String memoryId;
    /** 所属用户 */
    private Long userId;
    /** 会话标题 */
    private String title;
    /** 提问条数 */
    private Integer questionCount;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 最后活动时间 */
    private LocalDateTime updateTime;
}
