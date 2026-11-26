-- 对话：会话 / 记忆 / token 用量 / 待人工

create table if not exists chat_session (
    memory_id varchar(64) not null comment '会话编号，同时作为对话记忆编号',
    user_id bigint not null comment '用户主键',
    title varchar(100) not null comment '会话标题',
    question_count int not null default 0 comment '提问条数',
    create_time datetime not null comment '创建时间',
    update_time datetime not null comment '最后活动时间',
    primary key (memory_id),
    key idx_chat_session_user (user_id, update_time)
) engine=innodb comment='对话会话';

-- 已有库若缺列，执行：
-- alter table chat_session add column question_count int not null default 0 comment '提问条数' after title;

create table if not exists chat_memory (
    memory_id varchar(64) not null comment '对话记忆编号',
    messages_json mediumtext not null comment '对话消息JSON',
    update_time datetime not null comment '落库时间',
    primary key (memory_id)
) engine=innodb comment='对话记忆';

create table if not exists chat_token_usage (
    usage_id bigint not null comment '用量主键',
    input_tokens int not null comment '输入 token',
    output_tokens int not null comment '输出 token',
    cache_hit_tokens int not null default 0 comment '缓存命中 token',
    total_tokens int not null comment '本次合计 token',
    create_time datetime not null comment '记录时间',
    primary key (usage_id)
) engine=innodb comment='提问 token 用量';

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
) engine=innodb comment='待人工解答登记';
