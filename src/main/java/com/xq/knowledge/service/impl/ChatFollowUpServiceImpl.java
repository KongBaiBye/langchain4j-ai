package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.ChatFollowUp;
import com.xq.knowledge.domain.vo.ChatFollowUpVo;
import com.xq.knowledge.mapper.ChatFollowUpMapper;
import com.xq.knowledge.service.ChatFollowUpService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatFollowUpServiceImpl implements ChatFollowUpService {

    private static final String PHONE_PATTERN = "^1\\d{10}$";

    private final ChatFollowUpMapper followUpMapper;

    @Override
    public String record(String memoryId, String contactName, String phone, String question) {
        String name = trim(contactName);
        String mobile = trim(phone);
        String problem = trim(question);
        if (name.isEmpty()) {
            return "登记失败：请提供姓名。";
        }
        if (!mobile.matches(PHONE_PATTERN)) {
            return "登记失败：请提供 11 位手机号。";
        }
        if (problem.isEmpty()) {
            return "登记失败：请说明需要人工协助的问题。";
        }
        if (memoryId == null || memoryId.isBlank()) {
            return "登记失败：会话无效，请稍后重试。";
        }
        ChatFollowUp row = new ChatFollowUp();
        row.setMemoryId(memoryId.trim());
        row.setContactName(name);
        row.setPhone(mobile);
        row.setQuestion(problem.length() > 1000 ? problem.substring(0, 1000) : problem);
        row.setStatus("0");
        row.setCreateTime(LocalDateTime.now());
        followUpMapper.insert(row);
        return "已登记，人工稍后会联系。姓名：" + name + "，手机号：" + mobile + "，问题：" + row.getQuestion();
    }

    @Override
    public List<ChatFollowUpVo> list() {
        return followUpMapper.selectList(Wrappers.<ChatFollowUp>lambdaQuery()
                        .orderByAsc(ChatFollowUp::getStatus)
                        .orderByDesc(ChatFollowUp::getCreateTime))
                .stream()
                .map(row -> new ChatFollowUpVo(
                        row.getFollowUpId(),
                        row.getMemoryId(),
                        row.getContactName(),
                        row.getPhone(),
                        row.getQuestion(),
                        row.getStatus() == null || row.getStatus().isBlank() ? "0" : row.getStatus(),
                        row.getCreateTime()))
                .toList();
    }

    @Override
    public void updateStatus(Long followUpId, String status) {
        ChatFollowUp row = followUpMapper.selectById(followUpId);
        if (row == null) {
            throw new IllegalArgumentException("登记不存在");
        }
        row.setStatus(status);
        followUpMapper.updateById(row);
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
