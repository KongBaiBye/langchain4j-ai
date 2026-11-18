package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.ChatFollowUp;
import com.xq.knowledge.domain.vo.ChatFollowUpVo;
import com.xq.knowledge.mapper.ChatFollowUpMapper;
import com.xq.knowledge.service.ChatFollowUpService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatFollowUpServiceImpl implements ChatFollowUpService {

    private static final String PHONE_PATTERN = "^1\\d{10}$";
    private static final long MENU_ID = 24L;
    private static final long ADMIN_ROLE_ID = 1L;

    private final ChatFollowUpMapper followUpMapper;
    private final JdbcTemplate jdbc;

    /** 表不存在时建出来，并补上后台菜单 */
    @PostConstruct
    void createTable() {
        jdbc.execute("""
                create table if not exists chat_follow_up (
                    follow_up_id bigint not null comment '登记主键',
                    memory_id varchar(64) not null comment '来源会话',
                    contact_name varchar(64) not null comment '联系人姓名',
                    phone varchar(20) not null comment '手机号',
                    question varchar(1000) not null comment '未能解决的问题',
                    status char(1) not null default '0' comment '0未解决 1已解决',
                    create_time datetime not null comment '登记时间',
                    primary key (follow_up_id),
                    key idx_follow_up_time (create_time),
                    key idx_follow_up_status (status)
                ) engine=innodb comment='待人工解答登记'
                """);
        Integer statusColumn = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where table_schema = database()
                  and table_name = 'chat_follow_up'
                  and column_name = 'status'
                """, Integer.class);
        if (statusColumn == null || statusColumn == 0) {
            jdbc.execute("""
                    alter table chat_follow_up
                    add column status char(1) not null default '0' comment '0未解决 1已解决' after question,
                    add key idx_follow_up_status (status)
                    """);
        }
        jdbc.update("""
                insert ignore into sys_menu
                (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms)
                values (?, '待人工', 0, 4, 'follow-up', 'FollowUpView', 'C', '0', '0', 'chat:followUp:list')
                """, MENU_ID);
        jdbc.update("insert ignore into sys_role_menu (role_id, menu_id) values (?, ?)", ADMIN_ROLE_ID, MENU_ID);
    }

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
