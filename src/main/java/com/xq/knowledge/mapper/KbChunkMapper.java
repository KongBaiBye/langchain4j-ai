package com.xq.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xq.knowledge.domain.KbChunk;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 知识库切片表 */
@Mapper
public interface KbChunkMapper extends BaseMapper<KbChunk> {

    /**
     * 关键词检索：用 content 的全文索引（ngram）按相关度从高到低取前 limit 条。
     * 依赖 schema.sql 里的 ft_kb_chunk_content 索引，没建索引会报错。
     * 只查 embedding_id 和 content，embedding_id 用来和向量检索的结果去重。
     */
    @Select("""
            select embedding_id, content from kb_chunk
            where match(content) against(#{query} in natural language mode)
            order by match(content) against(#{query} in natural language mode) desc
            limit #{limit}
            """)
    List<KbChunk> searchByKeyword(@Param("query") String query, @Param("limit") int limit);
}
