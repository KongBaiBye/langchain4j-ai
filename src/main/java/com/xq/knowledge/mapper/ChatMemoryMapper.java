package com.xq.knowledge.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ChatMemoryMapper {

    /** 读取已落库的对话消息 */
    @Select("select messages_json from chat_memory where memory_id = #{memoryId}")
    String selectJson(String memoryId);

    /** 保存或覆盖对话消息 */
    @Insert("""
            insert into chat_memory (memory_id, messages_json, update_time)
            values (#{memoryId}, #{messagesJson}, now())
            on duplicate key update messages_json = values(messages_json), update_time = now()
            """)
    int upsert(@Param("memoryId") String memoryId, @Param("messagesJson") String messagesJson);

    /** 删除已落库的对话消息 */
    @Delete("delete from chat_memory where memory_id = #{memoryId}")
    int deleteByMemoryId(String memoryId);
}
