create table if not exists sys_user (
    user_id bigint not null,
    user_name varchar(30) not null,
    nick_name varchar(30) not null,
    password varchar(100) not null,
    status char(1) not null default '0',
    remark varchar(500) default null,
    create_time datetime default null,
    update_time datetime default null,
    primary key (user_id),
    unique key uk_sys_user_name (user_name)
) engine=innodb;

create table if not exists sys_role (
    role_id bigint not null,
    role_name varchar(30) not null,
    role_key varchar(100) not null,
    role_sort int not null default 0,
    status char(1) not null default '0',
    remark varchar(500) default null,
    create_time datetime default null,
    update_time datetime default null,
    primary key (role_id),
    unique key uk_sys_role_key (role_key)
) engine=innodb;

create table if not exists sys_menu (
    menu_id bigint not null,
    menu_name varchar(50) not null,
    parent_id bigint not null default 0,
    order_num int not null default 0,
    path varchar(200) not null default '',
    component varchar(255) default null,
    menu_type char(1) not null,
    visible char(1) not null default '0',
    status char(1) not null default '0',
    perms varchar(100) default null,
    primary key (menu_id)
) engine=innodb;

create table if not exists sys_user_role (
    user_id bigint not null,
    role_id bigint not null,
    primary key (user_id, role_id)
) engine=innodb;

create table if not exists sys_role_menu (
    role_id bigint not null,
    menu_id bigint not null,
    primary key (role_id, menu_id)
) engine=innodb;

insert ignore into sys_user (user_id, user_name, nick_name, password, status, remark, create_time)
values (1, 'admin', '管理员', '$2a$10$R1yn/74u6WvgAHHGryibUexJzZFq9Ol4Y1FlRTdrPQyAjkrjMdAKm', '0', '管理员', now());

insert ignore into sys_role (role_id, role_name, role_key, role_sort, status, remark, create_time)
values (1, '管理员', 'admin', 1, '0', '管理员', now());

insert ignore into sys_user_role (user_id, role_id) values (1, 1);

insert ignore into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms) values
(1, '控制台', 0, 1, 'console', 'ConsoleView', 'C', '0', '0', null),
(2, '系统管理', 0, 2, 'system', null, 'M', '0', '0', null),
(3, '用户管理', 2, 1, 'user', 'UserView', 'C', '0', '0', 'system:user:list'),
(4, '用户新增', 3, 1, '', null, 'F', '0', '0', 'system:user:add'),
(5, '用户修改', 3, 2, '', null, 'F', '0', '0', 'system:user:edit'),
(6, '用户删除', 3, 3, '', null, 'F', '0', '0', 'system:user:remove'),
(7, '重置密码', 3, 4, '', null, 'F', '0', '0', 'system:user:resetPwd'),
(8, '角色管理', 2, 2, 'role', 'RoleView', 'C', '0', '0', 'system:role:list'),
(9, '角色新增', 8, 1, '', null, 'F', '0', '0', 'system:role:add'),
(10, '角色修改', 8, 2, '', null, 'F', '0', '0', 'system:role:edit'),
(11, '角色删除', 8, 3, '', null, 'F', '0', '0', 'system:role:remove'),
(12, '菜单管理', 2, 3, 'menu', 'MenuView', 'C', '0', '0', 'system:menu:list'),
(13, '菜单新增', 12, 1, '', null, 'F', '0', '0', 'system:menu:add'),
(14, '菜单修改', 12, 2, '', null, 'F', '0', '0', 'system:menu:edit'),
(15, '菜单删除', 12, 3, '', null, 'F', '0', '0', 'system:menu:remove');

insert ignore into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms) values
(16, '文件管理', 2, 4, 'oss', 'OssView', 'C', '0', '0', 'system:oss:list'),
(17, '文件上传', 16, 1, '', null, 'F', '0', '0', 'system:oss:upload'),
(18, '文件下载', 16, 2, '', null, 'F', '0', '0', 'system:oss:download'),
(19, '文件删除', 16, 3, '', null, 'F', '0', '0', 'system:oss:remove'),
(20, '存储配置', 16, 4, '', null, 'F', '0', '0', 'system:ossConfig:edit');

insert ignore into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms) values
(21, '知识库', 0, 3, 'rag', 'RagView', 'C', '0', '0', 'rag:document:list'),
(22, '文档上传', 21, 1, '', null, 'F', '0', '0', 'rag:document:upload'),
(23, '查看切片', 21, 2, '', null, 'F', '0', '0', 'rag:chunk:list');

insert ignore into sys_role_menu (role_id, menu_id) values
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7),
(1, 8), (1, 9), (1, 10), (1, 11), (1, 12), (1, 13), (1, 14), (1, 15),
(1, 16), (1, 17), (1, 18), (1, 19), (1, 20),
(1, 21), (1, 22), (1, 23);

create table if not exists sys_oss (
    oss_id bigint not null,
    file_name varchar(255) not null,
    original_name varchar(255) not null,
    file_suffix varchar(20) not null default '',
    url varchar(500) not null,
    file_size bigint not null default 0,
    service varchar(20) not null default 'local',
    create_by varchar(64) default null,
    create_time datetime default null,
    primary key (oss_id)
) engine=innodb;

create table if not exists sys_oss_config (
    oss_config_id bigint not null,
    config_key varchar(20) not null,
    access_key varchar(255) not null default '',
    secret_key varchar(255) not null default '',
    bucket_name varchar(255) not null default '',
    endpoint varchar(255) not null default '',
    is_https char(1) not null default 'N',
    status char(1) not null default 'Y',
    primary key (oss_config_id),
    unique key uk_sys_oss_config_key (config_key)
) engine=innodb;

insert ignore into sys_oss_config (oss_config_id, config_key, access_key, secret_key, bucket_name, endpoint, is_https, status)
values (1, 'minio', 'Rf7ZW78xFRO37iznXrrR', 'N2IJVi9ZCHLBcWwAGXgB5dhS0TOc0txt0L3rgo8D', 'langchain4j-ai', '127.0.0.1:9000', 'N', 'Y');
