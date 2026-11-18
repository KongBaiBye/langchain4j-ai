# 项目长期备忘

## 环境

- 前端：Vite + Vue 3 + TypeScript + Element Plus；构建命令 `npm --prefix frontend run build`。
- 后端：Spring Boot 4 / Java 21。终端默认 `JAVA_HOME` 可能是 JDK8；编译或测试用 `JAVA_HOME=E:/jdk/ms-21.0.11 PATH="E:/jdk/ms-21.0.11/bin:$PATH" mvn ...`。
- Vite 构建长期提示主 chunk 超 500KB，非阻塞。

## 控制台数据口径

- 控制台概览接口：`GET /api/console/overview`。
- 会话趋势按 `chat_session.update_time` 的“最后往来日期”统计，不代表完整逐日活动历史。
- Token 数据来自 `chat_token_usage`；已扩展输入/输出合计、每日拆分和今日/本周/本月/总数。周为本周周一起，月为本月 1 日起。
- 文档类型分布与切片量 TOP 6 来自 `kb_document` 的 `file_suffix` / `chunk_count`。
- 控制台顶部中间的文档/文件/用户/提问统计行已按用户要求移除。
- 不要虚构文档处理状态、RAG 命中率、费用、用户/会话级 Token 等无表字段支撑的指标。
