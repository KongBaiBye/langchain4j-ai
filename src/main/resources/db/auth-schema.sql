create table if not exists sys_user (
    user_id bigint not null auto_increment,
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
    role_id bigint not null auto_increment,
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
    menu_id bigint not null auto_increment,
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
