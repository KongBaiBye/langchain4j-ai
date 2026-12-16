-- langchain4j-ai 全量建表（新库：先执行本文件，再执行 init.sql）

-- ---------- 认证与系统管理 ----------
create table if not exists sys_user (
    user_id bigint not null comment '用户主键',
    user_name varchar(30) not null comment '登录账号',
    nick_name varchar(30) not null comment '显示名称',
    password varchar(100) not null comment '密码密文',
    status char(1) not null default '0' comment '状态：0正常 1停用',
    remark varchar(500) default null comment '备注',
    create_time datetime default null comment '创建时间',
    update_time datetime default null comment '更新时间',
    primary key (user_id),
    unique key uk_sys_user_name (user_name)
) engine=innodb comment='用户';

create table if not exists sys_role (
    role_id bigint not null comment '角色主键',
    role_name varchar(30) not null comment '角色名称',
    role_key varchar(100) not null comment '角色标识',
    role_sort int not null default 0 comment '显示顺序',
    status char(1) not null default '0' comment '状态：0正常 1停用',
    remark varchar(500) default null comment '备注',
    create_time datetime default null comment '创建时间',
    update_time datetime default null comment '更新时间',
    primary key (role_id),
    unique key uk_sys_role_key (role_key)
) engine=innodb comment='角色';

create table if not exists sys_menu (
    menu_id bigint not null comment '菜单主键',
    menu_name varchar(50) not null comment '菜单名称',
    parent_id bigint not null default 0 comment '上级菜单，0表示顶级',
    order_num int not null default 0 comment '显示顺序',
    path varchar(200) not null default '' comment '路由地址',
    component varchar(255) default null comment '前端组件名',
    menu_type char(1) not null comment '类型：M目录 C菜单 F按钮',
    visible char(1) not null default '0' comment '是否显示：0显示 1隐藏',
    status char(1) not null default '0' comment '状态：0正常 1停用',
    perms varchar(100) default null comment '权限标识',
    primary key (menu_id)
) engine=innodb comment='菜单';

create table if not exists sys_user_role (
    user_id bigint not null comment '用户主键',
    role_id bigint not null comment '角色主键',
    primary key (user_id, role_id)
) engine=innodb comment='用户角色';

create table if not exists sys_role_menu (
    role_id bigint not null comment '角色主键',
    menu_id bigint not null comment '菜单主键',
    primary key (role_id, menu_id)
) engine=innodb comment='角色菜单';

create table if not exists sys_oss (
    oss_id bigint not null comment '文件主键',
    file_name varchar(255) not null comment '桶中的对象名',
    original_name varchar(255) not null comment '原始文件名',
    file_suffix varchar(20) not null default '' comment '文件后缀，含点',
    url varchar(500) not null comment '对象访问地址',
    file_size bigint not null default 0 comment '文件大小，单位字节',
    service varchar(20) not null default 'local' comment '存储服务标识',
    create_by varchar(64) default null comment '上传人账号',
    create_time datetime default null comment '上传时间',
    primary key (oss_id)
) engine=innodb comment='对象存储文件';

create table if not exists sys_oss_config (
    oss_config_id bigint not null comment '配置主键',
    config_key varchar(20) not null comment '配置标识',
    access_key varchar(255) not null default '' comment '访问密钥',
    secret_key varchar(255) not null default '' comment '私有密钥',
    bucket_name varchar(255) not null default '' comment '桶名称',
    endpoint varchar(255) not null default '' comment '访问站点',
    is_https char(1) not null default 'N' comment '是否HTTPS：Y是 N否',
    status char(1) not null default 'Y' comment '是否启用：Y启用 N停用',
    primary key (oss_config_id),
    unique key uk_sys_oss_config_key (config_key)
) engine=innodb comment='对象存储配置';

create table if not exists sys_logininfor (
    info_id bigint not null comment '登录日志主键',
    user_name varchar(50) not null default '' comment '登录账号',
    nick_name varchar(30) not null default '' comment '昵称',
    ipaddr varchar(128) not null default '' comment '登录 IP',
    device_type varchar(20) not null default '' comment '登录设备类型',
    status char(1) not null default '0' comment '状态：0成功 1失败',
    msg varchar(255) not null default '' comment '提示信息',
    login_time datetime default null comment '登录时间',
    primary key (info_id),
    key idx_sys_logininfor_time (login_time)
) engine=innodb comment='登录日志';

create table if not exists sys_oper_log (
    oper_id bigint not null comment '操作日志主键',
    title varchar(50) not null default '' comment '模块标题',
    oper_perms varchar(100) not null default '' comment '权限标识',
    business_type int not null default 0 comment '业务类型：0其它 1新增 2修改 3删除',
    method varchar(200) not null default '' comment '方法名',
    request_method varchar(10) not null default '' comment '请求方式',
    oper_url varchar(255) not null default '' comment '请求地址',
    oper_ip varchar(128) not null default '' comment '操作 IP',
    oper_name varchar(50) not null default '' comment '操作人员',
    oper_param varchar(2000) not null default '' comment '请求参数',
    json_result varchar(2000) not null default '' comment '返回结果',
    status int not null default 0 comment '状态：0正常 1异常',
    error_msg varchar(2000) not null default '' comment '错误信息',
    oper_time datetime default null comment '操作时间',
    cost_time bigint not null default 0 comment '耗时毫秒',
    primary key (oper_id),
    key idx_sys_oper_log_time (oper_time)
) engine=innodb comment='操作日志';

create table if not exists sys_dict_type (
    dict_id bigint not null comment '字典主键',
    dict_name varchar(100) not null comment '字典名称',
    dict_type varchar(100) not null comment '字典类型',
    status char(1) not null default '0' comment '状态：0正常 1停用',
    remark varchar(500) default null comment '备注',
    create_time datetime default null comment '创建时间',
    update_time datetime default null comment '更新时间',
    primary key (dict_id),
    unique key uk_sys_dict_type (dict_type)
) engine=innodb comment='字典类型';

create table if not exists sys_dict_data (
    dict_code bigint not null comment '字典数据主键',
    dict_sort int not null default 0 comment '显示顺序',
    dict_label varchar(100) not null comment '字典标签',
    dict_value varchar(100) not null comment '字典键值',
    dict_type varchar(100) not null comment '字典类型',
    status char(1) not null default '0' comment '状态：0正常 1停用',
    remark varchar(500) default null comment '备注',
    create_time datetime default null comment '创建时间',
    primary key (dict_code),
    key idx_sys_dict_data_type (dict_type)
) engine=innodb comment='字典数据';

create table if not exists sys_config (
    config_id bigint not null comment '参数主键',
    config_name varchar(100) not null comment '参数名称',
    config_key varchar(100) not null comment '参数键名',
    config_value varchar(500) not null comment '参数键值',
    config_type char(1) not null default 'N' comment '是否系统内置：Y是 N否',
    config_sort int not null default 0 comment '显示顺序',
    remark varchar(500) default null comment '备注',
    create_time datetime default null comment '创建时间',
    update_time datetime default null comment '更新时间',
    primary key (config_id),
    unique key uk_sys_config_key (config_key)
) engine=innodb comment='参数配置';

-- ---------- 对话 ----------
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
    model_name varchar(128) null comment '模型名称',
    stream char(1) not null default '0' comment '是否流式 0否 1是',
    first_token_ms bigint null comment '首字耗时毫秒',
    duration_ms bigint null comment '总耗时毫秒',
    create_time datetime not null comment '记录时间',
    primary key (usage_id),
    key idx_token_usage_time (create_time)
) engine=innodb comment='模型使用 / token 用量';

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

-- ---------- 知识库 ----------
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
    key idx_kb_chunk_doc (doc_id, chunk_index),
    -- 关键词检索用：ngram 分词，中文按 2 个字一组切词；已有旧库需手动 ALTER TABLE 补上
    fulltext key ft_kb_chunk_content (content) with parser ngram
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
