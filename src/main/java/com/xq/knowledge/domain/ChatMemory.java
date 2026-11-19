package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 对话记忆消息 */
@Getter
@Setter
@TableName("chat_memory")
public class ChatMemory {

    /** 对话记忆编号 */
    @TableId(type = IdType.INPUT)
    private String memoryId;
    /** 对话消息 JSON */
    private String messagesJson;
    /** 落库时间 */
    private LocalDateTime updateTime;
}
