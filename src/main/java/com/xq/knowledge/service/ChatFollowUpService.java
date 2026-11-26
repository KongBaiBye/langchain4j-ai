package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.ChatFollowUpVo;

/** 人工跟进登记与后台处理。 */
public interface ChatFollowUpService {

    /** 登记一条待人工解答的记录，校验不通过时返回说明 */
    String record(String memoryId, String contactName, String phone, String question);

    /** 后台分页查看登记，未解决在前，按时间倒序 */
    PageResult<ChatFollowUpVo> list(Long page, Long size);

    /** 更新是否已解决 */
    void updateStatus(Long followUpId, String status);
}
