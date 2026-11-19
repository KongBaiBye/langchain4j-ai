package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 待人工解答登记 */
@Getter
@Setter
@TableName("chat_follow_up")
public class ChatFollowUp {

    /** 登记主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long followUpId;
    /** 来源会话 */
    private String memoryId;
    /** 联系人姓名 */
    private String contactName;
    /** 手机号 */
    private String phone;
    /** 知识库未能解决的问题 */
    private String question;
    /** 处理状态：0 未解决，1 已解决 */
    private String status;
    /** 登记时间 */
    private LocalDateTime createTime;
}
