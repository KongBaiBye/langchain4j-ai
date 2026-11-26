-- 认证与系统管理：用户 / 角色 / 菜单 / 对象存储
-- 执行顺序建议：auth-schema.sql → chat-schema.sql → rag-schema.sql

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

insert ignore into sys_user (user_id, user_name, nick_name, password, status, remark, create_time)
values (1, 'admin', '管理员', '$2a$10$R1yn/74u6WvgAHHGryibUexJzZFq9Ol4Y1FlRTdrPQyAjkrjMdAKm', '0', '管理员', now());

insert ignore into sys_role (role_id, role_name, role_key, role_sort, status, remark, create_time)
values (1, '管理员', 'admin', 1, '0', '管理员', now());

insert ignore into sys_user_role (user_id, role_id) values (1, 1);

insert ignore into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms) values
(1, '控制台', 0, 1, 'console', 'ConsoleView', 'C', '0', '0', 'console:overview'),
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
(15, '菜单删除', 12, 3, '', null, 'F', '0', '0', 'system:menu:remove'),
(16, '文件管理', 2, 4, 'oss', 'OssView', 'C', '0', '0', 'system:oss:list'),
(17, '文件上传', 16, 1, '', null, 'F', '0', '0', 'system:oss:upload'),
(18, '文件下载', 16, 2, '', null, 'F', '0', '0', 'system:oss:download'),
(19, '文件删除', 16, 3, '', null, 'F', '0', '0', 'system:oss:remove'),
(20, '存储配置', 16, 4, '', null, 'F', '0', '0', 'system:ossConfig:edit'),
(21, '知识库', 0, 3, 'rag', 'RagView', 'C', '0', '0', 'rag:document:list'),
(22, '文档上传', 21, 1, '', null, 'F', '0', '0', 'rag:document:upload'),
(23, '查看切片', 21, 2, '', null, 'F', '0', '0', 'rag:chunk:list'),
(25, '文档删除', 21, 3, '', null, 'F', '0', '0', 'rag:document:remove'),
(24, '待人工', 0, 4, 'follow-up', 'FollowUpView', 'C', '0', '0', 'chat:followUp:list'),
(26, '字典管理', 2, 5, 'dict', 'DictView', 'C', '0', '0', 'system:dict:list'),
(27, '字典新增', 26, 1, '', null, 'F', '0', '0', 'system:dict:add'),
(28, '字典修改', 26, 2, '', null, 'F', '0', '0', 'system:dict:edit'),
(29, '字典删除', 26, 3, '', null, 'F', '0', '0', 'system:dict:remove'),
(30, '参数设置', 2, 6, 'config', 'ConfigView', 'C', '0', '0', 'system:config:list'),
(31, '参数新增', 30, 1, '', null, 'F', '0', '0', 'system:config:add'),
(32, '参数修改', 30, 2, '', null, 'F', '0', '0', 'system:config:edit'),
(33, '参数删除', 30, 3, '', null, 'F', '0', '0', 'system:config:remove');

insert ignore into sys_role_menu (role_id, menu_id) values
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7),
(1, 8), (1, 9), (1, 10), (1, 11), (1, 12), (1, 13), (1, 14), (1, 15),
(1, 16), (1, 17), (1, 18), (1, 19), (1, 20),
(1, 21), (1, 22), (1, 23), (1, 24), (1, 25),
(1, 26), (1, 27), (1, 28), (1, 29), (1, 30), (1, 31), (1, 32), (1, 33);

-- 已有库：控制台仅管理员可调接口（perms 补齐）
update sys_menu set perms = 'console:overview' where menu_id = 1 and (perms is null or perms = '');

insert ignore into sys_oss_config (oss_config_id, config_key, access_key, secret_key, bucket_name, endpoint, is_https, status)
values (1, 'minio', 'Rf7ZW78xFRO37iznXrrR', 'N2IJVi9ZCHLBcWwAGXgB5dhS0TOc0txt0L3rgo8D', 'langchain4j-ai', '127.0.0.1:9000', 'N', 'Y');
