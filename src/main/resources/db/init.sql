-- 初始化数据（先执行 schema.sql 建表，再执行本文件）
-- 默认管理员：admin / admin123

-- 管理员账号
insert ignore into sys_user (user_id, user_name, nick_name, password, status, remark, create_time)
values (1, 'admin', '管理员', '$2a$10$R1yn/74u6WvgAHHGryibUexJzZFq9Ol4Y1FlRTdrPQyAjkrjMdAKm', '0', '管理员', now());

-- 管理员角色
insert ignore into sys_role (role_id, role_name, role_key, role_sort, status, remark, create_time)
values (1, '管理员', 'admin', 1, '0', '管理员', now());

insert ignore into sys_user_role (user_id, role_id) values (1, 1);

-- 菜单
insert ignore into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms) values
(1, '控制台', 0, 1, 'console', 'ConsoleView', 'C', '0', '0', 'console:overview'),
(2, '系统管理', 0, 2, 'system', null, 'M', '0', '0', null),
(3, '用户管理', 2, 1, 'user', 'UserView', 'C', '0', '0', 'system:user:list'),
(4, '用户新增', 3, 1, '', null, 'F', '0', '0', 'system:user:add'),
(5, '用户修改', 3, 2, '', null, 'F', '0', '0', 'system:user:edit'),
(6, '用户删除', 3, 3, '', null, 'F', '0', '0', 'system:user:remove'),
(7, '重置密码', 3, 4, '', null, 'F', '0', '0', 'system:user:resetPwd'),
(40, '强制下线', 3, 5, '', null, 'F', '0', '0', 'system:user:kick'),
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
(33, '参数删除', 30, 3, '', null, 'F', '0', '0', 'system:config:remove'),
(34, '登录日志', 2, 7, 'login-log', 'LoginLogView', 'C', '0', '0', 'monitor:login:list'),
(36, '清空登录日志', 34, 1, '', null, 'F', '0', '0', 'monitor:login:remove'),
(37, '导出登录日志', 34, 2, '', null, 'F', '0', '0', 'monitor:login:export'),
(35, '操作日志', 2, 8, 'oper-log', 'OperLogView', 'C', '0', '0', 'monitor:oper:list'),
(38, '清空操作日志', 35, 1, '', null, 'F', '0', '0', 'monitor:oper:remove'),
(39, '导出操作日志', 35, 2, '', null, 'F', '0', '0', 'monitor:oper:export'),
(41, '模型使用日志', 2, 9, 'model-usage-log', 'ModelUsageLogView', 'C', '0', '0', 'monitor:model:list');

-- 管理员拥有全部菜单
insert ignore into sys_role_menu (role_id, menu_id) values
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 40),
(1, 8), (1, 9), (1, 10), (1, 11), (1, 12), (1, 13), (1, 14), (1, 15),
(1, 16), (1, 17), (1, 18), (1, 19), (1, 20),
(1, 21), (1, 22), (1, 23), (1, 24), (1, 25),
(1, 26), (1, 27), (1, 28), (1, 29), (1, 30), (1, 31), (1, 32), (1, 33),
(1, 34), (1, 35), (1, 36), (1, 37), (1, 38), (1, 39), (1, 41);

-- MinIO 存储配置
insert ignore into sys_oss_config (oss_config_id, config_key, access_key, secret_key, bucket_name, endpoint, is_https, status)
values (1, 'minio', 'Rf7ZW78xFRO37iznXrrR', 'N2IJVi9ZCHLBcWwAGXgB5dhS0TOc0txt0L3rgo8D', 'langchain4j-ai', '127.0.0.1:9000', 'N', 'Y');

-- 字典
insert ignore into sys_dict_type (dict_id, dict_name, dict_type, status, remark, create_time) values
(1, '系统状态', 'sys_normal_disable', '0', '通用启用停用', now()),
(2, '输入敏感词', 'sensitive_word', '0', '输入护栏过滤', now()),
(3, '输出敏感词', 'output_sensitive_word', '0', '输出护栏过滤回答中的敏感词', now());

insert ignore into sys_dict_data (dict_code, dict_sort, dict_label, dict_value, dict_type, status, remark, create_time) values
(1, 1, '正常', '0', 'sys_normal_disable', '0', null, now()),
(2, 2, '停用', '1', 'sys_normal_disable', '0', null, now()),
(3, 1, '傻逼', '傻逼', 'output_sensitive_word', '0', '示例输出敏感词，可在字典管理增删', now()),
(4, 2, '他妈的', '他妈的', 'output_sensitive_word', '0', '示例输出敏感词，可在字典管理增删', now()),
(5, 3, '操你妈', '操你妈', 'output_sensitive_word', '0', '示例输出敏感词，可在字典管理增删', now()),
(6, 4, '白痴', '白痴', 'output_sensitive_word', '0', '示例输出敏感词，可在字典管理增删', now()),
(7, 5, '滚蛋', '滚蛋', 'output_sensitive_word', '0', '示例输出敏感词，可在字典管理增删', now()),
(8, 6, '垃圾产品', '垃圾产品', 'output_sensitive_word', '0', '示例输出敏感词，可在字典管理增删', now()),
(9, 7, '赌博', '赌博', 'output_sensitive_word', '0', '示例输出敏感词，可在字典管理增删', now()),
(10, 8, '色情', '色情', 'output_sensitive_word', '0', '示例输出敏感词，可在字典管理增删', now());

-- 参数配置（游客限流、登录锁定、RAG 等）
insert ignore into sys_config (config_id, config_name, config_key, config_value, config_type, config_sort, remark, create_time) values
(1, '游客每分钟提问上限', 'guest.limit.chat-per-minute', '10', 'Y', 1, '同一 IP 每分钟最多提问次数', now()),
(2, '游客每天提问上限', 'guest.limit.chat-per-day', '200', 'Y', 2, '同一 IP 每天最多提问次数', now()),
(3, '游客跟进手机号每天上限', 'guest.limit.follow-up-per-phone-per-day', '5', 'Y', 3, '同一手机号每天最多登记人工跟进', now()),
(4, '游客跟进IP每天上限', 'guest.limit.follow-up-per-ip-per-day', '10', 'Y', 4, '同一 IP 每天最多登记人工跟进', now()),
(5, '登录失败锁定次数', 'login.lock.max-failures', '5', 'Y', 5, '同一账号连续失败达到次数后锁定', now()),
(6, '登录锁定分钟数', 'login.lock.minutes', '15', 'Y', 6, '登录失败锁定时长（分钟）', now()),
(7, 'RAG 向量检索条数', 'rag.max-results', '10', 'Y', 7, '向量检索（Redis）最多返回几段', now()),
(8, 'RAG 最低相似度', 'rag.min-score', '0.6', 'Y', 8, '低于该分数的切片丢弃', now()),
(9, 'RAG 切片长度', 'rag.chunk-size', '300', 'Y', 9, '文档切段最大字符数', now()),
(10, 'RAG 切片重叠', 'rag.chunk-overlap', '50', 'Y', 10, '相邻切段重叠字符数', now()),
(11, 'RAG 关键词检索条数', 'rag.keyword-results', '10', 'Y', 11, '关键词检索（MySQL 全文索引）最多返回几段', now()),
(12, 'RAG 重排保留条数', 'rag.rerank-top-n', '3', 'Y', 12, '向量与关键词结果合并重排后，保留前几段给大模型', now());
