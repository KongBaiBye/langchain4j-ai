package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.KbDocument;
import org.apache.ibatis.annotations.Mapper;

/** 知识库文档表 */
@Mapper
public interface KbDocumentMapper extends BaseMapper<KbDocument> {
}
