# AI 知识库

Spring Boot + LangChain4j 后端，Vue 3 前端放在 `frontend/`。对话使用 `@AiService` 流式返回，会话记忆存在本机 Redis `16379`。MySQL 库 `langchain4j-ai` 使用 MyBatis-Plus。先执行 `db/schema.sql` 建表，再执行 `db/init.sql` 初始化管理员、菜单、角色与配置（默认账号 `admin` / `admin123`）。已有库可执行 `db/patch-opt.sql` 补登录锁定、RAG 参数与日志/踢人菜单。

## 环境

- JDK 21（本机可用 `E:\jdk\ms-21.0.11`，默认 `JAVA_HOME` 如果仍是 JDK 8，Maven 会编译失败）
- Maven 3.9+
- Node.js 22+

## 启动

```powershell
$env:JAVA_HOME = "E:\jdk\ms-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
mvn spring-boot:run
```

另开一个终端：

```powershell
cd frontend
npm install
npm run dev
```

前端开发地址是 http://localhost （Vite 端口 80），`/api` 会代理到 http://localhost:28081 。健康检查：http://localhost:28081/actuator/health 。

数据库可用环境变量覆盖（缺省仍是本机 root/root）：

```powershell
$env:MYSQL_HOST = "127.0.0.1"
$env:MYSQL_PORT = "3306"
$env:MYSQL_USER = "root"
$env:MYSQL_PASSWORD = "root"
```

## 模型配置

编辑 `src/main/resources/application.yml`，取消 `langchain4j.open-ai` 注释并填入 key。接口兼容 OpenAI，也可改 `base-url` 指向百炼或 DeepSeek。对话模型和向量模型都要配置，上传和问答才会可用。不配置时应用仍能启动。
