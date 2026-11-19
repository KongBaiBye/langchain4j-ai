package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.KbChunk;
import org.apache.ibatis.annotations.Mapper;

/** 知识库切片表 */
@Mapper
public interface KbChunkMapper extends BaseMapper<KbChunk> {
}
