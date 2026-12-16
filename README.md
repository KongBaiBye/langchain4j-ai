# langchain4j-ai

企业知识库助手：Spring Boot + LangChain4j 做流式问答与按需 RAG，Vue 3 管理后台。模型先理解问题，需要内部资料时再调用检索工具；答不上来可登记人工跟进。

## 功能

- **流式对话**：SSE 输出；登录会话 / 游客会话；Markdown 渲染与知识库「来源」引用
- **按需 RAG**：LLM 自主决定是否调用知识库检索，避免寒暄误检索；检索为「向量 + 关键词 + 重排」混合方案；参数（条数、阈值、切片）可在系统配置里改
- **文档入库**：上传 txt / md / pdf / doc(x) / ppt(x) / html，Tika 解析、切片向量化；支持文档内嵌图
- **人工跟进**：资料不足时引导用户留姓名与手机号，后台可处理
- **安全护栏**：输入敏感词（AC 自动机）、输出围栏（敏感词过滤、幻觉检查，降低幻觉）；登录失败锁定；游客提问限流
- **系统管理**：用户 / 角色 / 菜单权限、参数配置、字典、对象存储（MinIO）、登录与操作日志、控制台概览
- **运维**：Actuator 健康检查 `/actuator/health`；日志清理与导出；强制下线

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Java 21、Spring Boot 4.1、LangChain4j 1.23、MyBatis-Plus、Sa-Token、Reactor |
| 存储 | MySQL、Redis（会话记忆 + 向量库 + Token）、MinIO |
| 模型 | OpenAI 兼容 Chat（默认 DeepSeek）、Ollama Embedding、本地 Rerank（llama.cpp）、Ollama 决策模型 |
| 前端 | Vue 3、Vite、TypeScript、Element Plus、marked |

## 使用的模型

一共 4 个模型，各管一件事：

| 用途 | 模型 | 运行方式 | 配置位置 |
|------|------|----------|----------|
| 对话（流式回答、决定是否调用工具） | `deepseek-flash`（DeepSeek，OpenAI 兼容接口） | 云端 API，需要 `DEEP_SEEK_API_KEY` | `langchain4j.open-ai.streaming-chat-model` |
| Embedding（文本转向量） | `embeddinggemma-2`，维度 768 | 本地 Ollama，`http://localhost:11434` | `langchain4j.ollama.embedding-model` |
| 重排 Rerank | `bge-reranker-v2-m3`（Q8_0 GGUF，约 636 MB） | 本地 llama.cpp 的 `llama-server`，`http://localhost:8012/v1/rerank` | `knowledge.rerank.url` |
| 幻觉输出护栏（判断回答有没有编造） | `tev1`（也可换 `nimble`） | 本地 Ollama | `knowledge.decision-model` |

每个模型在流程里的位置：

- **Embedding**：文档上传时，每个切片转成向量写入 Redis；提问时，检索语句也转成向量去 Redis 里比对。
- **Rerank**：向量和关键词两路检索合并后，把「问题 + 每个候选片段」成对打分，重新排序，只留前几条。分数是原始 logit，可为负数，只看相对顺序。
- **对话模型**：理解问题，按需调用 `searchKnowledge`，只依据返回的资料作答。
- **决策模型**：回答生成后，对照检索资料判断是否编造，不通过则拦截。

Ollama 目前没有原生 rerank 接口，所以重排单独用 llama.cpp 跑。

## 检索流程（searchKnowledge）

对话模型只会调用一个工具 `searchKnowledge`，下面的几步都在这个工具里完成，模型不感知：

```text
检索语句
  ├─ 向量检索：Redis，取 rag.max-results 条，且相似度 ≥ rag.min-score
  └─ 关键词检索：MySQL kb_chunk.content 的全文索引（ngram），取 rag.keyword-results 条
       ↓ 按 embeddingId 合并去重
  重排：调用本地 rerank 服务，取前 rag.rerank-top-n 条
       ↓
  返回给对话模型，并记录「来源」与文档内嵌图
```

- 关键词检索用的是 MySQL 全文索引的相关度排序，不是严格意义上的 BM25；短于 2 个字的查询词基本命不中。
- 关键词检索失败（比如没建全文索引）或 rerank 服务没启动时，只会在日志里打 `WARN`，检索仍然继续：前者只用向量结果，后者按合并顺序取前几条。
- 每次检索会在日志里打印两行 `INFO`：各路命中条数、重排后的名次与分数，方便调参。

## 对话流程

```text
用户提问
  → 输入护栏（敏感词等）
  → LLM 理解问题
  → 需要资料？→ 调用 searchKnowledge（向量 + 关键词 → 重排）→ 带引用回答
  → 输出护栏（决策模型检查幻觉）
  → 需要人工？→ 信息齐全后调用 submitHumanFollowUp
  → SSE 流式返回（可附 [[SOURCES]] 与未引用图片）
```

## 环境要求

- JDK 21+
- Maven 3.9+
- Node.js 20+（推荐 22）
- MySQL 8
- Redis（默认端口 `16379`，可在配置里改）
- Ollama（本地 embedding，默认 `embeddinggemma-2`，维度 768；另有决策模型 `tev1`）
- llama.cpp 的 `llama-server`（本地 rerank，模型 `bge-reranker-v2-m3`，见下文「启动 rerank 服务」）
- MinIO（文档与附件存储，可在管理后台改配置）
- 可用的 Chat 模型 API Key（OpenAI 兼容）

## 快速开始

### 1. 准备数据库

创建库 `langchain4j-ai`，依次执行：

```text
src/main/resources/db/schema.sql   # 建表
src/main/resources/db/init.sql     # 管理员、菜单、角色、默认配置
```

**已有旧库升级**（`schema.sql` 用的是 `create table if not exists`，不会改已存在的表，需要手动执行）：

```sql
-- 关键词检索：给切片正文加全文索引（ngram 分词，支持中文）
ALTER TABLE kb_chunk ADD FULLTEXT KEY ft_kb_chunk_content (content) WITH PARSER ngram;

-- 参数设置：增加排序列，沿用原来的顺序
ALTER TABLE sys_config ADD COLUMN config_sort int NOT NULL DEFAULT 0 COMMENT '显示顺序' AFTER config_type;
UPDATE sys_config SET config_sort = config_id WHERE config_id <= 12;
```

然后重新执行一遍 `init.sql`（用的是 `insert ignore`，只会补上缺少的参数行，如 `rag.keyword-results`、`rag.rerank-top-n`，不会覆盖已有值）。

### 2. 启动 rerank 服务

重排需要单独起一个本地服务，不起也能用（会退回合并顺序），但没有重排效果。

**安装（一次性）**

1. 下载 llama.cpp 的 Windows 版（CPU 版即可，该模型很小），解压得到 `llama-server.exe`：https://github.com/ggml-org/llama.cpp/releases
2. 下载模型 `bge-reranker-v2-m3-Q8_0.gguf`（约 636 MB），来源 `gpustack/bge-reranker-v2-m3-GGUF`；国内可用镜像站 `hf-mirror.com`。

**启动脚本**（我这台机器上放在桌面的 `start-rerank.bat`，路径按你自己的安装位置改）：

```bat
@echo off
title rerank server :8012
E:\tools\llama.cpp\bin\llama-server.exe -m E:\tools\llama.cpp\models\bge-reranker-v2-m3-Q8_0.gguf --reranking --port 8012 -ub 2048
pause
```

参数说明：`--reranking` 开启 `/v1/rerank` 接口；`--port 8012` 要和 `knowledge.rerank.url` 一致；`-ub 2048` 放宽单次输入长度（该模型要求「问题 + 片段」不超过它，默认 512，片段长会报错）。关掉窗口即停止服务，重启电脑后需要重新运行。

**验证**

```powershell
curl.exe http://127.0.0.1:8012/health
curl.exe http://127.0.0.1:8012/v1/rerank -H "Content-Type: application/json" -d '{\"query\":\"年假怎么申请\",\"documents\":[\"年假申请流程\",\"食堂午餐时间\"],\"top_n\":2}'
```

返回的 `results` 按分数从高到低，`index` 对应 `documents` 的下标。

### 3. 配置后端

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

确认 Redis、Ollama（embedding 与决策模型）、rerank 服务、MinIO 已启动，且与 `application.yml` / 后台「对象存储」配置一致。

### 4. 启动后端

```bash
mvn spring-boot:run
```

需要 JDK 21。如果系统默认是低版本 JDK，先在当前终端切换：

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

默认端口：**28081**。健康检查：http://localhost:28081/actuator/health

### 5. 启动前端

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
| `rag.max-results` | 向量检索（Redis）返回段数 | 10 |
| `rag.keyword-results` | 关键词检索（MySQL 全文索引）返回段数 | 10 |
| `rag.rerank-top-n` | 重排后保留段数，交给对话模型 | 3 |
| `rag.min-score` | 向量检索最低相似度（只过滤向量这一路） | 0.6 |
| `rag.chunk-size` / `rag.chunk-overlap` | 切段长度 / 重叠 | 300 / 50 |

参数设置页的列表按「排序」列升序显示，可在新增 / 修改时调整。

模型相关在 `application.yml`：`langchain4j.open-ai`（Chat）、`langchain4j.ollama.embedding-model`（向量）、`knowledge.decision-model`（幻觉护栏）、`knowledge.rerank.url`（重排）。Chat 接口兼容 OpenAI，可把 `base-url` / `model-name` 换成百炼、官方 OpenAI 等。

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
2. 未配置 Chat API Key 时应用仍可启动，但对话不可用；未就绪 Ollama / 向量库时，上传与检索会失败；rerank 服务没起只会跳过重排。
3. 直接改数据库里的 `sys_config` 不会刷新后端的参数缓存，需重启后端，或在后台「参数设置」里点一次保存。
4. 同账号允许多端登录（`sa-token.is-concurrent: true`）；管理端可对用户强制下线。
5. 请勿把本地 IDE 目录（如 `.idea/`、`.openidea/`）、密钥和真实 MinIO 凭证提交到公开仓库。

## License

未指定开源协议。若公开发布，请自行补充 `LICENSE`。
