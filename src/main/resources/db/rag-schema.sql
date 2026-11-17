create table if not exists kb_document (
    doc_id bigint not null,
    oss_id bigint not null,
    original_name varchar(255) not null,
    file_suffix varchar(20) not null default '',
    file_size bigint not null default 0,
    chunk_count int not null default 0,
    create_by varchar(64) default null,
    create_time datetime default null,
    primary key (doc_id),
    key idx_kb_document_oss (oss_id)
) engine=innodb;

create table if not exists kb_chunk (
    chunk_id bigint not null,
    doc_id bigint not null,
    chunk_index int not null,
    content mediumtext not null,
    embedding_id varchar(64) not null,
    create_time datetime default null,
    primary key (chunk_id),
    key idx_kb_chunk_doc (doc_id, chunk_index)
) engine=innodb;

insert ignore into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms) values
(21, '知识库', 0, 3, 'rag', 'RagView', 'C', '0', '0', 'rag:document:list'),
(22, '文档上传', 21, 1, '', null, 'F', '0', '0', 'rag:document:upload'),
(23, '查看切片', 21, 2, '', null, 'F', '0', '0', 'rag:chunk:list');

insert ignore into sys_role_menu (role_id, menu_id) values
(1, 21), (1, 22), (1, 23);
