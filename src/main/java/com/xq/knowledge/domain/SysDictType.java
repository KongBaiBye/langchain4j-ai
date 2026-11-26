package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 字典类型 */
@Getter
@Setter
@TableName("sys_dict_type")
public class SysDictType {

    @TableId(type = IdType.ASSIGN_ID)
    private Long dictId;
    private String dictName;
    private String dictType;
    /** 状态：0 正常，1 停用 */
    private String status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
