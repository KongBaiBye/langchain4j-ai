-- 数据字典与参数设置
-- 建议在 auth-schema.sql 之后执行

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
    remark varchar(500) default null comment '备注',
    create_time datetime default null comment '创建时间',
    update_time datetime default null comment '更新时间',
    primary key (config_id),
    unique key uk_sys_config_key (config_key)
) engine=innodb comment='参数配置';

insert ignore into sys_dict_type (dict_id, dict_name, dict_type, status, remark, create_time)
values (1, '系统状态', 'sys_normal_disable', '0', '通用启用停用', now());

insert ignore into sys_dict_data (dict_code, dict_sort, dict_label, dict_value, dict_type, status, remark, create_time) values
(1, 1, '正常', '0', 'sys_normal_disable', '0', null, now()),
(2, 2, '停用', '1', 'sys_normal_disable', '0', null, now());

insert ignore into sys_config (config_id, config_name, config_key, config_value, config_type, remark, create_time) values
(1, '游客每分钟提问上限', 'guest.limit.chat-per-minute', '10', 'Y', '同一 IP 每分钟最多提问次数', now()),
(2, '游客每天提问上限', 'guest.limit.chat-per-day', '200', 'Y', '同一 IP 每天最多提问次数', now()),
(3, '游客跟进手机号每天上限', 'guest.limit.follow-up-per-phone-per-day', '5', 'Y', '同一手机号每天最多登记人工跟进', now()),
(4, '游客跟进IP每天上限', 'guest.limit.follow-up-per-ip-per-day', '10', 'Y', '同一 IP 每天最多登记人工跟进', now());
