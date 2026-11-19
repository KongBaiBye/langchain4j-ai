package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.KbChunkImage;
import org.apache.ibatis.annotations.Mapper;

/** 切片与嵌入图关联表 */
@Mapper
public interface KbChunkImageMapper extends BaseMapper<KbChunkImage> {
}
