create table if not exists chat_session (
    memory_id varchar(64) not null,
    user_id bigint not null,
    title varchar(100) not null,
    create_time datetime not null,
    update_time datetime not null,
    primary key (memory_id),
    key idx_chat_session_user (user_id, update_time)
) engine=innodb;

create table if not exists chat_memory (
    memory_id varchar(64) not null,
    messages_json mediumtext not null,
    update_time datetime not null,
    primary key (memory_id)
) engine=innodb;
