package com.xq.knowledge.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ChatMemoryMapper {

    @Select("select messages_json from chat_memory where memory_id = #{memoryId}")
    String selectJson(String memoryId);

    @Insert("""
            insert into chat_memory (memory_id, messages_json, update_time)
            values (#{memoryId}, #{messagesJson}, now())
            on duplicate key update messages_json = values(messages_json), update_time = now()
            """)
    int upsert(@Param("memoryId") String memoryId, @Param("messagesJson") String messagesJson);

    @Delete("delete from chat_memory where memory_id = #{memoryId}")
    int deleteByMemoryId(String memoryId);
}
