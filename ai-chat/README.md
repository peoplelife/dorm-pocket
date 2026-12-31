# AI Chat API

基于 FastAPI 的对话和文档 RAG 服务，提供知识库管理、文档上传与索引、检索预览和流式对话。

## 功能

- RAG 知识库管理、检索和 Server-Sent Events (SSE) 对话
- PostgreSQL、Redis 与可配置的 LLM provider
- 在线检索评测集、样本管理和历史报告；完成范围与下一步见 [评测进度](docs/rag-evaluation-progress.md)
- 评测时可开启答案生成，复用正式 RAG Prompt，并由版本化评审 Prompt 评价相关性、正确性和忠实性；未填参考答案时不评正确性。

## 环境要求

- Python 3.12 或更高版本
- [uv](https://docs.astral.sh/uv/)
- PostgreSQL 和 Redis
- 调用模型服务所需的 API key

## 安装与运行

```bash
uv sync
```

在项目根目录创建 `.env`，按实际环境设置数据库、Redis 和模型服务配置。例如：

```dotenv
DATABASE_URL=postgresql+asyncpg://postgres:postgres@localhost:5432/ai_agent_course
REDIS_URL=redis://localhost:6379/0
DEFAULT_LLM_PROVIDER=deepseek
DEFAULT_MODEL=deepseek-chat
SUPPORTED_MODELS=deepseek-chat
DEEPSEEK_API_KEY=your-api-key
```

配置项及默认值见 [`app/core/config.py`](app/core/config.py)。保留 DeepSeek、OpenAI 和 Qwen 的厂商连接配置及模型类型，供后续接入；当前已实现的生成模型适配为 DeepSeek。`SUPPORTED_MODELS` 是以英文逗号分隔的启用模型，默认仅 `deepseek-chat`，`DEFAULT_MODEL` 必须在该列表中。模型前缀路由保留 DeepSeek、Qwen 和 GPT 的识别，配置不限定为单一厂商；实际调用仍需对应 Provider 实现，尚未接入的厂商会明确报错。未知模型不会回退到 DeepSeek。修改配置后重启服务生效。

先启动 PostgreSQL 和 Redis；首次运行及更新数据库结构时统一执行：

```bash
uv run alembic upgrade head
```

启动开发服务器：

```bash
uv run uvicorn app.main:app --reload
```

服务默认地址为 <http://127.0.0.1:8000>，交互式 API 文档为 <http://127.0.0.1:8000/docs>。健康检查接口为 `/api/v1/health` 和 `/api/v1/health/redis`。

## RAG 文档服务

文档 RAG 使用 `DATABASE_URL` 指向 PostgreSQL，并要求数据库已安装 pgvector 扩展。另需配置内部服务凭证、私有文件目录和 Embedding 服务：

```dotenv
RAG_SERVICE_TOKEN=replace-with-a-random-secret
RAG_DOCUMENT_ROOT=D:/private/ai-chat-documents
RAG_EMBEDDING_BASE_URL=https://api.siliconflow.cn/v1
RAG_EMBEDDING_API_KEY=your-api-key
RAG_EMBEDDING_MODEL=BAAI/bge-m3
RAG_RERANK_ENABLED=false
RAG_RERANK_BASE_URL=https://api.siliconflow.cn/v1
RAG_RERANK_API_KEY=your-api-key
RAG_RERANK_MODEL=BAAI/bge-reranker-v2-m3
RAG_RERANK_CANDIDATE_K=20
```

确认 `DATABASE_URL` 指向正确数据库且当前角色有安装 `vector` 扩展及创建表的权限，再执行上述 `uv run alembic upgrade head`。已运行旧迁移的数据库沿用 `0001_rag_tables` 版本，无需重新建表或清空数据。

索引和查询统一使用公共配置中的 `RAG_EMBEDDING_*`，知识库的 `embedding_model` 仅记录创建时的模型。当前向量维度固定为 1024；更换模型后必须重建所有已有文档索引，并在重建完成前停止查询，避免新旧向量混用。

重排默认关闭。设置 `RAG_RERANK_ENABLED=true`、填写 `RAG_RERANK_API_KEY` 并重启 Python 后，检索先召回至少 `RAG_RERANK_CANDIDATE_K` 条候选，再由 SiliconFlow 重排并取前 `top_k` 条。流式对话、检索预览与评测共用该链路；重排失败会明确报错，不自动降级。结果中的 `similarity` 仍是向量相似度，返回顺序由重排决定。评测报告的配置快照记录重排开关、模型和候选数量。无需数据库迁移或重新索引。

后续修改模型表结构时，生成并检查迁移文件，再升级数据库：

```bash
uv run alembic revision --autogenerate -m "describe schema change"
uv run alembic upgrade head
uv run alembic check
```

文档上传和重建索引由 FastAPI 请求同步完成，只需启动 API：

```bash
uv run uvicorn app.main:app --reload
```

请求会依次完成文件保存、解析、切块、Embedding 和片段写入，成功返回时文档状态为 `ready`。请求失败或中断时不会后台续跑，调用方需要重新上传或重建。`RAG_DOCUMENT_ROOT` 是 FastAPI 使用的私有目录，不应映射为静态资源目录。所有表均由根目录 Alembic 迁移管理并放在 PostgreSQL `public` schema。

文档解析结果为 `ParsedDocument / ParsedSegment`，切分结果为独立的 `ChunkResult / ChunkDocument`，不复用解析对象。切分配置集中在 `app/document_chunking/schemas.py` 的 `ChunkConfig`；上传和重建沿用知识库已有的 `chunk_size / chunk_overlap`，单位为字符。默认 `paragraph` 策略先按段落、换行和标点递归切分，超长段落继续拆分；`fixed_size` 仅作为内部可选兜底。重叠不跨解析片段（章节或 PDF 页），`min_chunk_size` 仅用于尝试合并短块，不能合并的短块仍保留。

解析能力独立放在 `app/document_parsing/`（`schemas.py` 定义解析对象，`service.py` 提供解析入口）；切分能力独立放在 `app/document_chunking/`。切分模块的 `schemas.py` 定义类型和配置，`chunkers.py` 实现 `BaseChunker / ParagraphChunker / FixedSizeChunker`，`chunker_factory.py` 按策略选择算法，`service.py` 提供统一入口。新增算法时实现 `split_spans()`，返回解析片段内的字符区间，并添加策略及工厂映射；来源元数据和短块合并复用基类。两个模块均不依赖 RAG、数据库或 Embedding，由 RAG 管理服务编排。

片段的页码、章节、文档 ID 和 generation 沿用原有结构化列；现有 `metadata` JSON 保存切分策略、参数、解析片段序号及字符偏移。偏移基于规范化后的解析片段，不是原始文件的字节位置。成功入库时同步记录文档和片段的 `parser_version / splitter_version`，不新增数据库表或列。`token_count` 当前仍为字符数估算，元数据通过 `token_count_method=character_estimate` 标识，不应作为模型上下文的精确 token 预算。已有文档需要重建索引才会补齐这些元数据。

普通/RAG 会话通过 `/api/v1/rag/conversations` 管理，消息入口为 `/{conversationId}/messages/stream`。流包含 `start/sources/message/done/error`，最终回答持久化成功后才发送 `done`；失败或取消时保存已生成的部分回答。等待模型期间每约 15 秒发送 `: ping`，单次生成上限为 180 秒。

## 测试

全链路追踪统一使用 `X-Trace-Id` 请求/响应头。Java JSON 和 SSE 事件使用 `traceId`，Python JSON 使用 `trace_id`；它们携带同一个值。外部 ID 仅接受 1～128 位字母、数字或 `._:-`，缺失或非法时由公共中间件生成。`clientRequestId` 仅用于消息幂等，与追踪 ID 无关。升级时先运行 `uv run alembic upgrade head`，保留历史消息的追踪值。

```bash
uv run python -m unittest discover -s tests
```

真实 PostgreSQL 的会话可靠性检查需要显式开启，会保留标记为验证用途的合成会话：

```powershell
$env:RUN_RAG_POSTGRES_CHECKS='1'
uv run python -m unittest tests.test_rag_conversations_postgres -v
```

列表分页依赖位于 `app/dependencies/pagination.py`：`PageParams` 统一 `page / page_size` 参数，`Page[T]` 统一 `items / total / page / pageSize` 响应。知识库、文档和会话列表从第 1 页开始，默认每页 20 条、最多 100 条；Repository 使用相同权限条件查询总数和分页数据。不再使用时间加 ID 的游标编码。消息历史仍按 `before_seq` 查询。

接口业务编排服务保留在 `app/services/`：`rag_management_service.py` 编排知识库和文档管理，`rag_retrieval_service.py` 承担检索，`rag_conversation_service.py` 承担会话和流式生成。文档解析、切分及提示词服务分别归属 `app/document_parsing/`、`app/document_chunking/`、`app/prompts/`。

答案生成能力位于 `app/answer_generation/service.py`，统一复用 LLM Provider；未指定模型时读取公共配置 `DEFAULT_MODEL`，调用方也可以传入已支持的模型。RAG 会话只负责检索、Prompt 组装和消息持久化，其他 Agent 或评测流程可复用生成器并传入自己的 Prompt 消息。

正式 RAG 与答案评测共用 [回答输入构造](app/rag/answering.py)，统一来源编号、每条前 1200 字符、`rag_qa@v1` 和无证据回复；会话历史、持久化及评测打分仍由各自业务服务编排。RAG 和页面 Agent 共用 [流等待工具](app/utils/streaming.py) 处理心跳、总时限和取消清理，业务错误事件及状态更新留在调用方。

未接入的问答缓存、限流函数及对应配置已删除；Redis 继续用于页面生成工作区。

## App 独立导购 Agent

`app/shopping_assistant` 复用公共 AnswerGenerator，独立实现工具循环、Prompt、状态与增量解析，不依赖 PageAgent/RAG 会话业务。Java 代理路径为 /v1/app/assistant，内部路径 /api/v1/shopping-assistant：POST /messages（原JSON）、POST /messages/stream（SSE）、GET /conversations、GET /conversations/{id}/messages、DELETE /conversations/{id}。只接受 Java 服务身份，不供 App 直连。六工具只读，金额由 Java 核算，用户加购继续走 CA02。

源码运行时，在现有 `ai-chat/.env` 配置 DATABASE_URL（PostgreSQL）、RAG_SERVICE_TOKEN（与 Java 一致）、ASSISTANT_BUSINESS_BASE_URL（Java私有地址）、REDIS_URL 和现有模型连接。ASSISTANT_SESSION_TTL_SECONDS=1800 仅控制缓存；模型轮次4、工具8、总时限27秒的上限保持，受Java剩余deadline限制。保留 DeepSeek/OpenAI/Qwen 配置，当前实际Provider为DeepSeek。

PostgreSQL 的独立 assistant_conversations / assistant_messages 长期保存成功消息、完整推荐快照和会话条件；Redis 仅缓存最近六轮文字与处理锁。已有会话先核对 PG 更新时间，缓存失配/过期从PG恢复。失败不提交半轮、不保存推理或长期画像。MySQL 不变；执行 AI 原有 Alembic 的 [0006迁移](migrations/versions/0006_add_shopping_assistant_history.py)，命令见 [会话迁移说明](../deploy/commands/2026-12-30-01-enable-ai.md)。本轮未连接实际 PostgreSQL 或执行迁移。

生产配置和发布顺序见 [AI 上线步骤](../deploy/commands/2026-12-30-01-enable-ai.md)。只使用原 `deploy/compose.yaml`、`.env` 和 Java `application-prod.yml`，默认部署 `admin`、`app`、`api`、`ai`、`mysql`、`postgres`、`redis` 七个服务。首次先拉取 `ai postgres`、启动 `postgres redis` 并手工完成 Alembic 迁移，成功后启动全部服务或批准发布。CD 固定拉取 `admin app api ai` 后启动全部服务，生产发布仍需人工审批。PostgreSQL 镜像为 `pgvector/pgvector:pg16`，数据库和用户名均为 `dorm_pocket_ai`。

所有 AI 参数续写服务器原 `deploy/.env`：`POSTGRES_PASSWORD`、`RAG_SERVICE_TOKEN`、`DEEPSEEK_API_KEY`、`DEEPSEEK_BASE_URL`、`DEFAULT_LLM_PROVIDER`、`DEFAULT_MODEL`、`SUPPORTED_MODELS`。其中 PostgreSQL 密码、随机内部服务令牌和实际模型密钥必须准备好，真实值不提交。Compose 逐项通过 `environment` 注入所需变量，并固定 `APP_ENV=production`、`DEBUG=false`、PostgreSQL 连接、内部无密码 Redis、Java 工具地址和导购预算，不将整份 `.env` 注入容器。Java 在原挂载的 `deploy/application-prod.yml` 填 `http://ai:8000` 和同一 `RAG_SERVICE_TOKEN`；Python 通过 `http://api:3000` 调用工具。容器迁移直接使用 `alembic`，源码环境保留 `uv run`。配置已准备不表示已连接数据库、执行迁移或上线。

模型工具参数必须含 changes，无变化传空对象；调用时不依赖content。执行节点移除changes并从会话补齐核算条件。模型错参（含候选规格重复）和核算工具未放同批最后的顺序错误，均回传工具错误；同批未执行调用逐一配对，在原4轮/8次内修正，不自动重发网络。当前 shopping_assistant@v5，旧v1～v4保留。SSE只流出公开text；工具核算后的说明计入相同模型预算，公开说明使用独立的ModelExplanation校验，允许沿用recommendation/no_match标签，但最终回复类型、卡片和金额保持Java结果；PG提交后才发done。

本次必要检查：`uv run --no-sync python -m unittest tests.test_shopping_assistant tests.test_shopping_assistant_history tests.test_shopping_assistant_stream`。历史不因新对话或Redis过期丢失；模型只读最近十二条文字、当前条件及上次推荐指代。H5和App构建不能替代原生真机与真实模型新流链路验收。
