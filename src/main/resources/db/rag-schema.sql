-- 知识库：文档 / 切片 / 嵌入图

create table if not exists kb_document (
    doc_id bigint not null comment '知识库文档主键',
    oss_id bigint not null comment '对象存储文件主键',
    original_name varchar(255) not null comment '原始文件名',
    file_suffix varchar(20) not null default '' comment '文件后缀，含点',
    file_size bigint not null default 0 comment '文件大小，单位字节',
    chunk_count int not null default 0 comment '切片数量',
    create_by varchar(64) default null comment '上传人账号',
    create_time datetime default null comment '上传时间',
    primary key (doc_id),
    key idx_kb_document_oss (oss_id)
) engine=innodb comment='知识库文档';

create table if not exists kb_chunk (
    chunk_id bigint not null comment '切片主键',
    doc_id bigint not null comment '知识库文档主键',
    chunk_index int not null comment '切片序号，从0开始',
    content mediumtext not null comment '切片正文',
    embedding_id varchar(64) not null comment 'Redis向量记录编号',
    embedding mediumtext null comment '向量，JSON数组',
    create_time datetime default null comment '创建时间',
    primary key (chunk_id),
    key idx_kb_chunk_doc (doc_id, chunk_index)
) engine=innodb comment='知识库切片';

create table if not exists kb_document_image (
    image_id bigint not null comment '嵌入图主键',
    doc_id bigint not null comment '知识库文档主键',
    oss_id bigint not null comment '对象存储文件主键',
    image_index int not null comment '抽取序号，从1开始',
    original_name varchar(255) not null comment '原始文件名',
    create_time datetime default null comment '创建时间',
    primary key (image_id),
    key idx_kb_document_image_doc (doc_id, image_index),
    key idx_kb_document_image_oss (oss_id)
) engine=innodb comment='知识库文档嵌入图';

create table if not exists kb_chunk_image (
    id bigint not null comment '关联主键',
    chunk_id bigint not null comment '切片主键',
    image_id bigint not null comment '嵌入图主键',
    image_index int not null comment '图序号，对应正文中的图N',
    primary key (id),
    unique key uk_kb_chunk_image (chunk_id, image_id),
    key idx_kb_chunk_image_image (image_id)
) engine=innodb comment='知识库切片与嵌入图关联';
