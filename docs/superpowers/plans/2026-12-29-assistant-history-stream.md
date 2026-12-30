# App 导购会话持久化与流式回复实施计划

> **For agentic workers:** 使用现有工作区并行处理互不重叠的 Python 存储、Java 转发、App 展示与 Agent 生成任务；保留已有未提交工作，不提交、不部署。

**Goal:** PostgreSQL 长期保存聊天，App 支持真实文字流、历史切换和滚动跟随，新对话保留旧记录。

**Architecture:** App Bearer → Java `/v1/app/assistant` → Python `/api/v1/shopping-assistant`。Python 独立导购表保存成功轮次的完整文字、推荐快照及会话条件；Redis 仅缓存最近十二条文字和处理锁。公共 SQLAlchemy、模型流和 SSE 能力复用，PageAgent/RAG 的业务方法、工具、状态与会话表不复用。

**Tech Stack:** uni-app / Vue / Pinia，Java 21 / Spring MVC，FastAPI / SQLAlchemy / PostgreSQL / Alembic / Redis。

**Spec:** 根 spec.md、AI 导购助手需求规格说明书、AI 导购助手技术设计文档及用户 2026-12-29 的 PostgreSQL 决定。

## 统一边界

- 商品、客户、订单仍在 MySQL；本次不修改 Java MySQL 表，不访问业务库。
- 沿用现有 UUID、客户可信身份、4 次模型和 8 次工具上限、27 秒 Agent 时限；不记录推理内容。
- 长期历史无 Redis TTL；缓存过期从 PostgreSQL 恢复。失败与取消不提交半轮回复。
- 新对话只切换空白上下文，首条消息才创建数据库会话；DELETE 仅用于明确删除。
- 所有列表和历史均按可信 customerId 限定，客户端不传 owner。
- 网络生成不持有数据库事务；`done` 只能在 PostgreSQL 提交成功后发送。
- 新文件 UTF-8 无 BOM、LF；已有文件保留编码、换行和无关修改。

## 共享 HTTP 契约

Java 与 Python 相同的相对路径：

| 方法与路径 | 请求 | 成功 data |
|---|---|---|
| GET `/conversations` | page=1、pageSize=20（1～50） | `{items:[{conversationId,title,createdAt,updatedAt}],page,pageSize,total}`，updatedAt 倒序 |
| GET `/conversations/{id}/messages` | page=1、pageSize=30（1～50） | `{conversationId,items:[{messageId,role,text,createdAt,replyType,recommendation}],page,pageSize,total}`；page=1 为最新一页，该页 items 按时间正序 |
| POST `/messages` | 原 `{conversationId:null或UUID,text}` | 原完整 Message，保留已有契约 |
| POST `/messages/stream` | 同上 | `text/event-stream`，下表事件 |
| DELETE `/conversations/{id}` | 无 | 原成功包装，明确删除历史和缓存 |

会话标题取首次成功用户问题前 40 字，不额外调用模型。历史 user 的 replyType/recommendation 为 null，assistant 保存最终完整值。历史排序采用 createdAt、messageId 稳定排序（同轮用户时间早于助手）。

| SSE event | JSON data | 语义 |
|---|---|---|
| start | `{conversationId,messageId}` | 本轮助手 ID，可能是尚未提交的新会话 |
| status | `{text}` | 如正在查找零食，仅显示临时状态 |
| delta | `{text}` | 仅公开文字增量，不含 JSON 决策、工具参数或推理 |
| done | 原完整 Message `{conversationId,messageId,expiresAt,replyType,text,recommendation}` | PostgreSQL 提交后发出；最终文字和推荐为权威值 |
| error | `{code,message}` | 开流后的业务/服务错误，使用中文；不提交部分结果 |

`expiresAt` 继续保留为近期上下文缓存到期时间，不是聊天删除时间。收到 done 前不允许加购。Java 读取并验证 done 的原 DTO 后转发；流结束未收到 done/error 属于中断。

## Task 1：Python 会话与历史 API

Files: `ai-chat/app/models/shopping_assistant.py`、新 history repository、现有 Redis repository/service/API/DTO/dependencies、Alembic 新 revision、相关测试。

- [x] 独立两表 conversations/messages，外部 customerId 无跨库外键；索引支持归属列表和会话消息分页。
- [x] 成功轮次在短事务保存两条消息、完整推荐快照、当前条件及上次推荐；读取最近十二条构建模型上下文。
- [x] 缓存失效可从数据库恢复；历史和删除按客户隔离。
- [x] service 增加流式事件生成器，调用 `agent.run(..., emit=async_callback)`，成功持久化后 done，释放锁覆盖整个流生命周期。
- [x] 保留非流式接口，新 GET 历史接口；流开始前检查身份/归属，流内错误转 error。
- [x] 有价值的定向测试：缓存失效恢复、归属、成功提交后 done、失败不提交。

## Task 2：Java 鉴权代理

Files: App assistant DTO/Client/Service/Controller 与必要的公共技术传输，已有相关测试。

- [x] 增加分页历史代理和流接口；异步前捕获 customerId/clientType/trace/deadline。
- [x] 使用现有服务凭证和可信身份头，不依赖后台模块；上游非成功在开流前转既有错误。
- [x] SSE 及时 flush，done 使用现有严格 Message DTO 核验；关闭上游流。
- [x] 最小测试覆盖身份头、SSE 事件转发、历史路径与分页。

## Task 3：App 流式与会话交互

Files: `app/src/api/request.ts`、assistant API/types/store、`AssistantSheet.vue`、实际使用的 SSE 工具和相关测试。

- [x] 请求公共层复用当前 Bearer、API 地址、clientType、401 和错误提示；H5 分块 UTF-8 解码，App 用内置 plus.net.XMLHttpRequest 增量文本，无新原生插件。
- [x] store 增量更新助手消息，done 应用最终推荐；换号中断并丢弃迟到事件，关闭面板可继续接收。
- [x] 新对话不调用 DELETE；首次打开恢复最近会话，轻量历史列表可切换并加载更早消息。
- [x] 原本在底部才跟随输出，用户上翻暂停，回底/自己发送重新跟随。
- [x] 验证 SSE 中文分块、store 事件与 H5/原生构建；不声称未执行的真机验证。

## Task 4：Agent 真实流式与文档整合

Files: `ai-chat/app/shopping_assistant/agent.py`、同域流解析、`app/prompts/shopping_assistant.py`/registry、定向测试；AI 需规/技术设计/三端 README/spec/部署执行说明。

- [x] 独立累加模型工具调用 delta，完整参数再校验执行；保留 v4 工具错误回传能力。
- [x] JSON 决策只流出公开 text 字段；推荐核算后在原模型轮数/时限内生成公开说明，卡片金额保持 Java 权威结果；不事后拆字伪装流式。
- [x] Prompt 新版本，旧版本不改。
- [x] 文档区分实现、构建、数据库未迁移与原生未验证；部署说明使用 AI 现有 Alembic，生产 compose 本次不启用 AI。
- [x] 汇总定向验证结果，检查本次 diff 与编码，无依据不扩大测试范围。

## 实施记录

- 2026-12-29：用户明确选择 PostgreSQL；以上契约用于三端协作。未执行迁移、生产部署、提交或推送。

- 实施完成：Python两表/历史/流式服务，Java可信代理，App历史/增量/滚动，独立Agent v5公开文字流与工具增量解析均已接线。
- Python：26项定向测试通过；PG表/索引DDL静态编译、Alembic0006接0005链检查通过，未连接真实数据库。
- Java：JDK21下指定AppAssistantHistoryStreamTest、AppAssistantClientTest、AppAssistantServiceTest、AppAssistantControllerStreamTest、AppHttpContractTest定向命令通过（34项）。开流前Accept为SSE的JSON错误问题已由实际MVC复现并最小修复。
- App：24项定向unit、vue-tsc、development模式H5/App构建通过；App构建仅向当前进程临时注入localhost地址，未写配置。6项助手浏览器用例通过，新增ReadableStream用例实证文字增量及底部跟随/上翻暂停/回底恢复。
- 文档：需求V0.4、技术V0.6、spec0.75及三端运行说明/接口索引已同步；相关链接与UTF-8检查通过，原CRLF/LF保留，diff按cr-at-eol约定检查通过。
- 启用边界：本机.env尚未配置DATABASE_URL，5432未见监听；未运行PG迁移、真实模型新流链路、Android/iOS真机、生产部署、提交或推送。先按deploy/commands/2026-12-30-01-enable-ai.md配置并手工迁移。
