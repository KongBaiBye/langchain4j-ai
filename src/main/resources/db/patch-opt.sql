-- 已有库增量：登录锁定 / RAG 参数 / 日志与踢人菜单（可重复执行）
insert ignore into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms) values
(40, '强制下线', 3, 5, '', null, 'F', '0', '0', 'system:user:kick'),
(36, '清空登录日志', 34, 1, '', null, 'F', '0', '0', 'monitor:login:remove'),
(37, '导出登录日志', 34, 2, '', null, 'F', '0', '0', 'monitor:login:export'),
(38, '清空操作日志', 35, 1, '', null, 'F', '0', '0', 'monitor:oper:remove'),
(39, '导出操作日志', 35, 2, '', null, 'F', '0', '0', 'monitor:oper:export');

insert ignore into sys_role_menu (role_id, menu_id) values
(1, 40), (1, 36), (1, 37), (1, 38), (1, 39);

insert ignore into sys_config (config_id, config_name, config_key, config_value, config_type, remark, create_time) values
(5, '登录失败锁定次数', 'login.lock.max-failures', '5', 'Y', '同一账号连续失败达到次数后锁定', now()),
(6, '登录锁定分钟数', 'login.lock.minutes', '15', 'Y', '登录失败锁定时长（分钟）', now()),
(7, 'RAG 检索条数', 'rag.max-results', '3', 'Y', '向量检索最多返回几段', now()),
(8, 'RAG 最低相似度', 'rag.min-score', '0.85', 'Y', '低于该分数的切片丢弃', now()),
(9, 'RAG 切片长度', 'rag.chunk-size', '300', 'Y', '文档切段最大字符数', now()),
(10, 'RAG 切片重叠', 'rag.chunk-overlap', '50', 'Y', '相邻切段重叠字符数', now());
