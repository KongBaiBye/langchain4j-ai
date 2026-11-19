package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.ChatFollowUp;
import org.apache.ibatis.annotations.Mapper;

/** 待人工解答登记表 */
@Mapper
public interface ChatFollowUpMapper extends BaseMapper<ChatFollowUp> {
}
