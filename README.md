# langchain4j-ai

企业知识库助手：Spring Boot + LangChain4j 做流式问答与按需 RAG，Vue 3 管理后台。模型先理解问题，需要内部资料时再调用检索工具；答不上来可登记人工跟进。

## 功能

- **流式对话**：SSE 输出；登录会话 / 游客会话；Markdown 渲染与知识库「来源」引用
- **按需 RAG**：LLM 自主决定是否调用知识库检索，避免寒暄误检索；参数（条数、阈值、切片）可在系统配置里改
- **文档入库**：上传 txt / md / pdf / doc(x) / ppt(x) / html，Tika 解析、切片向量化；支持文档内嵌图
- **人工跟进**：资料不足时引导用户留姓名与手机号，后台可处理
- **安全护栏**：输入敏感词（AC 自动机）、输出围栏；登录失败锁定；游客提问限流
- **系统管理**：用户 / 角色 / 菜单权限、参数配置、字典、对象存储（MinIO）、登录与操作日志、控制台概览
- **运维**：Actuator 健康检查 `/actuator/health`；日志清理与导出；强制下线

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Java 21、Spring Boot 4.1、LangChain4j 1.23、MyBatis-Plus、Sa-Token、Reactor |
| 存储 | MySQL、Redis（会话记忆 + 向量库 + Token）、MinIO |
| 模型 | OpenAI 兼容 Chat（默认 DeepSeek）、Ollama Embedding |
| 前端 | Vue 3、Vite、TypeScript、Element Plus、marked |

## 对话流程

```text
用户提问
  → 输入护栏（敏感词等）
  → LLM 理解问题
  → 需要资料？→ 调用 searchKnowledge（向量检索）→ 带引用回答
  → 需要人工？→ 信息齐全后调用 submitHumanFollowUp
  → SSE 流式返回（可附 [[SOURCES]] 与未引用图片）
```

## 环境要求

- JDK 21+
- Maven 3.9+
- Node.js 20+（推荐 22）
- MySQL 8
- Redis（默认端口 `16379`，可在配置里改）
- Ollama（本地 embedding，默认 `embeddinggemma-2`，维度 768）
- MinIO（文档与附件存储，可在管理后台改配置）
- 可用的 Chat 模型 API Key（OpenAI 兼容）

## 快速开始

### 1. 准备数据库

创建库 `langchain4j-ai`，依次执行：

```text
src/main/resources/db/schema.sql   # 建表
src/main/resources/db/init.sql     # 管理员、菜单、角色、默认配置
```

已有旧库、缺优化项菜单/配置时，再执行 `src/main/resources/db/patch-opt.sql`。

### 2. 配置后端

编辑 `src/main/resources/application.yml`，或用环境变量覆盖：

```powershell
# MySQL（缺省 127.0.0.1 / root / root）
$env:MYSQL_HOST = "127.0.0.1"
$env:MYSQL_PORT = "3306"
$env:MYSQL_USER = "root"
$env:MYSQL_PASSWORD = "your-password"

# Chat 模型（application.yml 里默认指向 DeepSeek）
$env:DEEP_SEEK_API_KEY = "sk-xxx"
```

确认 Redis、Ollama embedding、MinIO 已启动，且与 `application.yml` / 后台「对象存储」配置一致。

### 3. 启动后端

```bash
mvn spring-boot:run
```

默认端口：**28081**。健康检查：http://localhost:28081/actuator/health

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

开发地址：http://localhost （Vite 端口 80），`/api` 代理到 `http://localhost:28081`。

生产构建：`cd frontend && npm run build`，将 `frontend/dist` 交由 Nginx 等托管，并反代 `/api` 到后端。

## 默认账号

| 账号 | 密码 | 说明 |
|------|------|------|
| `admin` | `admin123` | 全权限管理员（见 `init.sql`） |

上线前请立刻改密，并更换 `init.sql` 里的 MinIO 默认密钥。

## 主要配置项

系统参数表 `sys_config`（也可在管理后台「参数设置」改）：

| 键 | 含义 | 默认 |
|----|------|------|
| `guest.limit.chat-per-minute` | 游客每分钟提问上限 | 10 |
| `guest.limit.chat-per-day` | 游客每天提问上限 | 200 |
| `login.lock.max-failures` | 连续登录失败锁定次数 | 5 |
| `login.lock.minutes` | 锁定时长（分钟） | 15 |
| `rag.max-results` | 检索返回段数 | 3 |
| `rag.min-score` | 最低相似度 | 0.85 |
| `rag.chunk-size` / `rag.chunk-overlap` | 切段长度 / 重叠 | 300 / 50 |

模型相关在 `application.yml` 的 `langchain4j.open-ai`（Chat）与 `langchain4j.ollama.embedding-model`（向量）。接口兼容 OpenAI，可把 `base-url` / `model-name` 换成百炼、官方 OpenAI 等。

## 目录结构

```text
langchain4j-ai/
├── frontend/                 # Vue 3 前端
├── src/main/java/com/xq/knowledge/
│   ├── aiservice/            # @AiService 流式助手
│   ├── auth/                 # Sa-Token、权限、操作日志切面
│   ├── controller/           # HTTP API
│   ├── rag/                  # 引用、检索上下文
│   ├── tools/                # 知识库检索、人工跟进 Tool
│   ├── service/              # 业务
│   └── config/               # 护栏、向量、Web 等
├── src/main/resources/
│   ├── application.yml
│   └── db/                   # schema / init / patch
└── pom.xml
```

## 接口一览（节选）

| 路径 | 说明 |
|------|------|
| `POST /api/auth/login` | 登录 |
| `POST /api/chat` | 登录用户流式对话 |
| `POST /api/chat/guest` | 游客流式对话 |
| `GET/POST /api/chat/sessions` | 会话列表 / 新建 |
| `/api/rag/**` | 知识库文档与切片 |
| `/api/system/**` | 用户、角色、菜单、配置、OSS 等 |
| `/api/chat/follow-ups` | 人工跟进 |
| `GET /actuator/health` | 健康检查 |

## 注意事项

1. **Embedding 维度**须与模型一致（当前配置 `dimension: 768`）。换模型后需清空 Redis 向量数据并重新上传文档。
2. 未配置 Chat API Key 时应用仍可启动，但对话不可用；未就绪 Ollama / 向量库时，上传与检索会失败。
3. 同账号允许多端登录（`sa-token.is-concurrent: true`）；管理端可对用户强制下线。
4. 请勿把本地 IDE 目录（如 `.idea/`、`.openidea/`）、密钥和真实 MinIO 凭证提交到公开仓库。

## License

未指定开源协议。若公开发布，请自行补充 `LICENSE`。
