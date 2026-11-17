create table if not exists chat_session (
    memory_id varchar(64) not null comment '会话编号，同时作为对话记忆编号',
    user_id bigint not null comment '用户主键',
    title varchar(100) not null comment '会话标题',
    create_time datetime not null comment '创建时间',
    update_time datetime not null comment '最后活动时间',
    primary key (memory_id),
    key idx_chat_session_user (user_id, update_time)
) engine=innodb comment='对话会话';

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
    total_tokens int not null comment '本次合计 token',
    create_time datetime not null comment '记录时间',
    primary key (usage_id)
) engine=innodb comment='提问 token 用量';
