# 寝口袋 AI 导购助手技术设计文档

## 1. 文档信息与设计结论

| 项目 | 内容 |
|---|---|
| 版本 | V0.6 |
| 日期 | 2026-12-29 |
| 状态 | PostgreSQL历史与流式源码完成定向验证；实际迁移、真实模型新流链路及原生设备未验证 |
| 需求依据 | [AI 导购助手需规 V0.4](./寝口袋_AI导购助手需求规格说明书.md) |
| 代码基线 | `feature/ai-development` 当前未提交工作区 |
| 适用范围 | H5、Android、iOS 的文字导购、预算组合、免配送凑单、用户确认普通购物袋加购 |
| 本文交付 | 选型理由、架构与时序、数据模型、对外和内部 API、核心模块实现方案 |

建议采用：**App 复用现有面板，Java 负责客户鉴权与业务事实，Python 使用单个导购 Agent 选择只读工具；推荐组合由 Java 核算，用户点击后复用 CA02 加购。**

本方案沿用 Java 业务后端与 Python AI 服务，导购仍独立于页面 Agent/RAG 业务。用户 2026-12-29 明确选择 PostgreSQL 长期保存聊天，新增独立 assistant_conversations、assistant_messages 两表；MySQL 仍为 26 表。新增流式、会话列表和历史三接口后，App 共 49 接口；AI 表使用原有 Alembic，不修改 Java MySQL schema。

用户已授权开发；Redis 缓存 1800 秒、最多4轮模型/8次工具/27秒 Agent 总时限保持。缓存到期不代表历史删除。正式隐私条款、性能及经营基线仍待完成。

### 1.1 App Agent 的独立边界

**以下边界按用户 2026-12-24 的明确要求执行：新 Agent 只服务 App 导购，独立实现，不调用、继承或改造原页面 Agent 的业务类和方法。工程公共基础能力可以复用。**

| 范围 | 本 App Agent 的处理方式 |
|---|---|
| Agent 自身 | 独立 ShoppingAssistantAgent、状态图、工具循环、Prompt、流式解析与会话上下文 |
| 原页面 Agent | 不依赖 `app/page_generation/`；不调用 PageAgent.run、stream、_build_graph、_decide、_execute_tool、_summarize 等方法 |
| 原页面工具与数据 | 不导入页面 tool_definitions/execute_tool、PageSpec、PageAgentState、页面预览/编译、模板文档检索或页面工作区 Repository |
| 工程公共调用 | AnswerGenerator.generate/stream、Provider、LLM 类型、Prompt、Redis、SQLAlchemy 连接、HTTP、追踪、SSE 格式与心跳、BaseSchema、ApiResponse |
| 第三方依赖 | 可继续使用工程已有 LangGraph 的 StateGraph/START/END；这是依赖库，不是调用原 PageAgent 的方法 |
| App 业务工具 | 独立定义下列六个工具，只连接商品、店铺、本人普通购物袋和只读组合核算 |

原页面 Agent 与 App 导购是两个独立功能，共享的是公共调用层。本文后续提到原页面模块，仅为说明现状和边界，不是将它作为导购的实现模板或调用入口。

### 1.2 App Agent 工具清单

以下是**供模型选择调用的六个工具**，已实现；参数、返回值和 Java 内部通道详见第 5.5 节。

| 工具名 | 中文用途 | 何时调用 | 是否修改业务数据 |
|---|---|---|---|
| `list_categories` | 查询可选分类 | 用户按品类选购，或需要先明确当前店铺分类 | 否 |
| `search_variants` | 搜索可购买的具体规格 | 按品类、关键词、单价上限和排除项寻找候选 | 否 |
| `get_variants` | 核对商品描述、规格、价格和可售量 | 推荐具体口味，或重新确认上轮提到的规格 | 否 |
| `get_shop_rules` | 查询配送费与免配送门槛 | 含配送预算或需要凑免配送 | 否 |
| `get_current_cart` | 读取本人普通购物袋 | 用户要求基于已有勾选商品凑单；不接受模型指定客户 ID | 否 |
| `build_recommendation` | 计算预算组合与凑单金额 | 已有明确条件和候选，需要形成可展示的商品组合 | 否，只读计算 |

Agent 按当前问题选择需要的工具，不是每轮固定把六个工具全部调用一次。单纯追问可以不查数据；需要真实卡片的推荐必须取得工具事实并经过组合核算。

“加入购物袋”是用户点击后由 App 调用的 CA02，不登记为模型工具。文字中的“帮我买”“就这些”不会使 Agent 直接修改购物袋。

## 2. 现有能力与选型理由

### 2.1 已核对的实现

| 能力 | 实际代码 | 当前可复用部分与缺口 |
|---|---|---|
| App 入口 | [FloatingAssistant.vue](./app/src/components/FloatingAssistant.vue)、[AssistantSheet.vue](./app/src/components/AssistantSheet.vue) | 保留拖动、气泡和素材；面板已接动态消息、真实商品/金额与用户加购 |
| App 购物袋 | [shop.ts](./app/src/stores/shop.ts)、[cart.ts](./app/src/api/cart.ts) | CA01～CA05 已接线；复用快照回填，不另建购物袋状态源 |
| App 身份 | [AppSecurityConfiguration.java](./admin-backend/src/main/java/com/dorm/modules/app/config/AppSecurityConfiguration.java)、[AppIdentity.java](./admin-backend/src/main/java/com/dorm/modules/app/security/AppIdentity.java) | 验证数据库随机会话 Bearer，获得客户 ID；与后台 JWT 分离 |
| 商品和店铺 | [CatalogService.java](./admin-backend/src/main/java/com/dorm/business/catalog/service/CatalogService.java)、[ShopService.java](./admin-backend/src/main/java/com/dorm/business/shop/service/ShopService.java) | 分类、商品详情、规格批查、真实配送规则；缺少按普通价和预算查询具体规格的导购能力 |
| 加购事务 | [CartService.java](./admin-backend/src/main/java/com/dorm/business/cart/service/CartService.java) | 一次 CA02 原子增加多规格；失败全回滚；不锁价、不占库存 |
| 模型调用 | [AnswerGenerator](./ai-chat/app/answer_generation/service.py)、[Provider 工厂](./ai-chat/app/llm/factory.py) | 支持非流式与流式、工具增量和 usage；实际 Provider 仍为 DeepSeek，保留其他厂商配置 |
| Agent 框架依赖 | [uv.lock](./ai-chat/uv.lock) | 已安装锁定 LangGraph；新建 App 导购图，不使用原 PageAgent 的类、方法或工具 |
| Prompt | [PromptService](./ai-chat/app/prompts/service.py)、[Registry](./ai-chat/app/prompts/registry.py) | 可复用注册、渲染和版本管理；需新增导购 Prompt，不修改已发布的 RAG/页面 Prompt |
| RAG 与流式 | [heartbeat_stream](./ai-chat/app/utils/streaming.py)、[format_sse](./ai-chat/app/utils/sse.py) | 仅复用公共协议/生命周期能力；不调用 RAG 会话或原页面 Agent 方法 |
| Java/Python 传输 | [AiServiceClient.java](./admin-backend/src/main/java/com/dorm/modules/ai/client/AiServiceClient.java)、[rag_auth.py](./ai-chat/app/dependencies/rag_auth.py) | 当前绑定后台用户身份；尚无 App 导购身份与 Python→Java 工具通道 |

### 2.2 技术选择

| 位置 | 建议选择 | 理由 |
|---|---|---|
| App | 现有 uni-app、Vue 3、TypeScript、Pinia 和公共 UI | 三端共用契约；保留现有主题、悬浮形象和操作习惯 |
| 业务服务 | Java 21、Spring Boot、现有 business 领域服务 | 价格、可售量、购物袋和配送规则已有归属；不在 Python 复制交易逻辑 |
| AI HTTP | 现有 FastAPI 0.143.1、Pydantic 2.14.1、httpx 0.28.1 | 已有路由、结构化模型、异步模型调用；版本以 `ai-chat/uv.lock` 为准 |
| Agent 编排 | 已有 LangGraph 1.2.20，独立 `ShoppingAssistantAgent` | 用明确节点表达工具选择与结束条件；不新增另一套 Agent 框架，不套用页面生成业务 |
| 首个验证模型 | 建议先验证配置中的 `deepseek-chat` | 已有 Provider，接入改动最少；工具质量、结构化结果和时延仍需实际样本验证 |
| 多厂商 | 保留 DeepSeek、OpenAI、Qwen 的配置和前缀路由 | 后续厂商接入仍按 Provider 扩展；有配置和路由不等于已经具备调用适配器 |
| 会话 | Python PostgreSQL 独立聊天表 + Redis 缓存/锁 | 历史长期保存，最近必要上下文可恢复；复用已有连接和 Alembic，不复制业务库或 RAG 会话模型 |
| 商品主数据 | 保留现有 MySQL 8.4 | Java 读取最新业务数据；Python 不直连业务库，不维护商品副本 |
| App 通信 | POST SSE + JSON 历史接口，保留原非流式消息接口 | H5 和原生使用同一协议；现有公共请求层统一身份和错误 |

保留 `DEFAULT_MODEL`、`SUPPORTED_MODELS` 和各厂商连接配置。App 不提供用户选模型入口，也不接收模型名或 API key。`AnswerGenerator.generate()` 未传 model 时读取默认模型；`infer_provider_from_model()` 只识别厂商，未知前缀明确报中文错误，不回退到其他厂商。后续接入 GPT 或 Qwen 时补齐对应 Provider，再在运行环境启用，不删除已有预留能力。

### 2.3 架构方案比较

| 方案 | 优点 | 代价或不适用点 | 本文选择 |
|---|---|---|---|
| Java 查询事实，Python Agent 按需调用私有只读工具 | 商品规则只有一份；可按需搜索、追问和凑单；模型没有写权限 | 要实现精确的内部认证和工具 HTTP 通道 | 推荐 |
| Java 一次打包候选，Python 只在快照内生成 | 调用链短，适合固定问答 | 复杂条件调整需要重新约定多阶段协议；工具只能看到预取范围 | 可作为更窄场景的备选，本稿不并行实现 |
| Python 直接查 MySQL，或把商品加入向量库 | Python 内查询方便 | 重复目录公开规则；价格库存副本会滞后；扩大数据库权限和维护范围 | 不采用 |

沿用固定服务地址和现有配置文件即可支撑当前两个服务。本期不接入 Nacos、服务网格、消息队列或多 Agent 平台。

## 3. 架构设计

### 3.1 系统架构图

```mermaid
flowchart LR
    U[H5 / Android / iOS] -->|App Bearer + JSON / SSE| A[Java AppAssistantController]
    A --> S[AppAssistantService]
    S -->|服务凭证 + 可信客户运行身份| P[Python 导购 API]
    P --> C[独立导购会话 Repository]
    C --> PG[(PostgreSQL 长期历史)]
    C --> R[(Redis 上下文缓存 / 处理锁)]
    P --> G[ShoppingAssistantAgent]
    G --> M[AnswerGenerator / Provider]
    M --> L[模型服务]
    G --> T[受控只读工具客户端]
    T -->|私有服务认证| I[Java AssistantToolController]
    I --> B[AssistantRecommendationService]
    B --> D[Catalog / Shop / Cart 领域服务]
    D --> DB[(现有 MySQL)]
    U -->|用户点击后 CA02| CART[现有 AppCartController / CartService]
    CART --> DB
```

图中导购组件和私有工具通道已实现，默认开启，尚未生产部署。模型只看到问题、必要历史与经过投影的工具数据；App Bearer、客户 ID、服务凭证和内部地址只存在于服务运行上下文。

### 3.2 各层职责

| 层 | 负责 | 不承接的职责 |
|---|---|---|
| App 面板与内存 store | 草稿、消息、发送状态、组合状态、展示和用户点击 | 不把本地金额当服务端事实，不持有模型密钥 |
| Java App 入口 | 验证客户会话、参数、组装可信内部身份、映射 App 错误、返回 Result | 不将客户包装成后台 `AuthenticatedUser` |
| Java 共享业务 | 可公开规格查询、本人购物袋读取、预算与费用计算、组合事实组装 | 不依赖 App/Python HTTP DTO，不调用模型 |
| Python 接口业务服务 | 会话归属、历史分页、短事务落库、缓存与锁、调用 Agent、提交后 done | 不复用 RAG 会话表或页面工作区 |
| Python 导购 Agent | 理解条件、选择工具、组织候选偏好、决定追问或结束 | 不直接执行 SQL、加购、下单、付款或修改库存 |
| 公共模型能力 | 消息、tool call、用量和供应商适配 | 不包含商品、预算或购物袋业务 |

Java 入口之间仍禁止相互 import 内部 Service、DTO、客户端。将当前 `AiServiceClient` 中真正共用的连接配置、HTTP 发送和传输异常部分提取至拟定的 `common/client/ai/AiHttpTransport`；后台 `modules/ai/client/AiServiceClient` 保留后台身份与原错误映射，App 使用自己的 `modules/app/client/assistant/AppAssistantClient`。公共传输不接受某一端的 Principal，不认识商品或 App 错误码，不顺便改写现有 SSE/下载行为。

Python 只在 `app/dependencies/service_auth.py` 提取两处确实共用的服务凭证校验；原 `get_rag_principal` 保留后台 owner 语义，新增导购依赖明确产生 `AssistantPrincipal(actor_type="app_customer", customer_id=...)`。不把 `RagPrincipal.owner_id` 当作学生客户身份。

### 3.3 一轮消息时序

```mermaid
sequenceDiagram
    participant App
    participant Java as Java App入口
    participant Py as Python导购服务
    participant Agent as 导购Agent
    participant Tool as Java只读工具
    participant LLM as 模型
    App->>Java: AIG03 POST /messages/stream {conversationId?,text}
    Java->>Java: Bearer鉴权、输入校验、设置总截止时间
    Java->>Py: 消息 + 可信身份头 + traceId + deadline
    Py->>Py: 校验本人会话，取得锁，缓存缺失时从PG恢复
    Py->>Agent: 问题、必要历史、当前条件
    loop 有限工具轮次且未超时
        Agent->>LLM: 版本化Prompt + 工具定义 + 已有结果
        LLM-->>Agent: 受支持的tool calls或澄清结果
        Agent->>Tool: 按需查询 / 构建推荐
        Tool-->>Agent: 公开事实 / 权威金额 / 无可行组合原因
    end
    Agent-->>Py: status / 公开text增量 / 完整权威推荐
    Py->>Py: 短事务保存成功消息对和条件，更新缓存
    Py-->>Java: SSE start/status/delta，PG提交后done
    Java-->>App: SSE及时flush，done前不允许加购
    Note over App,Tool: 此过程没有购物袋、订单或库存写操作
    App->>Java: 用户点击后，CA01 + CT04预检
    App->>Java: CA02一次提交新增items
    Java-->>App: 完整购物袋快照，或原子失败
```

不在等待模型时开启或持有数据库事务、购物袋锁、规格锁。每次工具查询独立完成，推荐仅表示查询时事实，CA02 和正式结算继续承担其既有校验。

## 4. 数据模型

### 4.1 数据归属与现有表

| 数据 | 保存位置 | 关键关系和规则 |
|---|---|---|
| 客户及 App 会话 | 现有 `customers`、`customer_sessions` | 由 Java 验证；不向 Python 提供令牌、密码或联系方式 |
| 商品分类和规格 | 现有 `categories`、`products`、`product_variants` | 仅启用分类、上架商品、启用规格可公开；可售量来自实存减占用 |
| 配送规则 | 现有 `shop_settings` | 读取普通配送费和免配送门槛，不复制到模型配置 |
| 普通购物袋 | 已有 `customer_carts`、`cart_items` | 客户维度持久化；新增推荐不形成第二份购物袋 |
| AI 当前会话 | Python PostgreSQL assistant_conversations + Redis 缓存 | 客户和 UUID 隔离；缓存到期从 PG 恢复条件与必要上下文 |
| 面板历史和草稿 | PostgreSQL assistant_messages 保存成功历史，Pinia 缓存当前页/草稿/流 | 历史可恢复；草稿和未完成增量不写数据库，不保存推理 |
| 调用与操作度量 | 服务端结构化日志；轻量事件接入见第 8 章 | 不新建经营分析表或日志查询后台 |

MySQL 现有表以 [schema.sql](./admin-backend/sql/schema.sql) 为准，本次不改 MySQL。聊天使用独立 PostgreSQL 两表，字段见4.4，迁移见 [0006](./ai-chat/migrations/versions/0006_add_shopping_assistant_history.py)。原 RAG 表仍独立，不混用 owner 或聊天业务。

### 4.2 Redis 上下文缓存与处理锁

key：`assistant:app_customer:{customerId}:conversation:{conversationId}`，成功后缓存1800秒；读取和失败不续期。已有会话先读 PostgreSQL 的本人会话元数据，updatedAt 一致时才使用缓存，否则读取数据库最新十二条文字重建；PG 提交后缓存写失败只记录受控日志，不将已成功聊天误报失败。

| 字段 | 类型 | 可空 | 用途与约束 |
|---|---|---|---|
| conversationId | UUID string | 否 | 服务端生成，首次成功返回 App |
| actorType | string | 否 | 固定 `app_customer`，不与后台 owner 混用 |
| customerId | decimal string | 否 | 归属核验用，不进入模型消息 |
| createdAt | UTC datetime | 否 | 首次成功创建时间 |
| updatedAt | UTC datetime | 否 | 最近成功回复时间 |
| expiresAt | UTC datetime | 否 | 近期上下文缓存到期时间，历史不会据此删除，返回给 App |
| constraints | AssistantConstraints | 否 | 当前条件，字段如下表 |
| history | Turn[] | 否 | 最近完成的六轮用户/助手文字，即最多十二条；不保存供应商推理内容 |
| lastRecommendation | object | 是 | 上次完成回复的 messageId、模式，以及每项的 productId、variantId、商品名、规格名、数量和理由，支持“这款不要”等指代；不是可继续使用的报价 |

`Turn` 完整字段为 `role:user/assistant`、`text:string`、`messageId:UUID string`、`createdAt:UTC datetime`。文本沿用用户最多 500 字、回复最多 2000 字；工具中间消息只在当前请求内使用，不跨轮保存整份目录结果。

| AssistantConstraints 字段 | 类型 | 可空 | 语义 |
|---|---|---|---|
| mode | enum | 否 | `recommend` / `top_up` |
| scenario | string | 是 | 用户明确给出的场景，用于建议措辞 |
| budgetCents | integer | 是 | 已明确预算，0～2147483647 分 |
| budgetBasis | enum | 是 | `items` / `additional_items` / `estimated_total`，与预算同时有值或同时为空 |
| keywords | string[] | 否 | 口味和品类关键词，不作为已验证营养标签 |
| excludedKeywords | string[] | 否 | 用户明确排除的名称或描述关键词 |
| excludedVariantIds | decimal string[] | 否 | 从当前历史中明确指向的排除规格；不以同名替代 ID |

更新条件按“保留未提及项、替换明确修改项、累加新排除项”处理。模型结构化输出必须区别未修改与明确清除，例如使用 `changes` 中字段是否出现表达更新，不把省略字段当作清空。历史截断后仍保留条件；不使用额外模型生成长期记忆或自动用户画像。

单会话一次处理一条消息。拟定独立 `...:processing` key，以 Redis `SET NX` 取得处理权，TTL 稍长于本轮服务端上限，结束时按持有者标识释放。它只满足需规中的同会话串行，不是订单请求键、分布式事务或自动重试机制。首次失败不保留半成品会话；后续失败不追加已完成历史。

AIG02 明确删除本人 PostgreSQL 会话和消息及 Redis 缓存；未知或其他客户 ID 统一按已删除处理。发送中的同会话不能删除，返回40912。关闭只隐藏面板，新对话只切换空白上下文，不调用DELETE。

### 4.3 运行对象与事实边界

| 对象 | 所在层 | 主要字段和用途 |
|---|---|---|
| AssistantRuntime | Python 内存 | Principal、traceId、deadline、固定工具客户端；不序列化到模型 Prompt |
| CandidateVariant | Java 领域/Python工具结果 | productId、variantId、商品名、规格名、公开描述、普通价、可售量；只读候选 |
| RecommendationDraft | 模型输出边界 | 候选规格的优先次序、简短理由与条件变更；不接受模型价格、图片、库存或计算金额 |
| Recommendation | Java 核算结果 | 真实卡片、数量、购物袋基数、预算与费用汇总；字段见 API |
| AssistantMessage | App 内存 | messageId、role、text、recommendation、组合本地状态 |

模型给出的 ID 必须来自本轮查询得到的候选集合。此处是外部模型输出边界校验；进入领域计算后依赖已验证类型，不逐层复制相同校验。

### 4.4 PostgreSQL 独立聊天表

复用 `app/db/session.py` 的 AsyncSessionLocal；每个数据库操作使用短 session/事务，等待模型期间不持有事务。两条成功消息与会话条件在同一事务提交，失败/取消不保存半轮。标题取首次成功问题前40字，不额外调用模型。

`assistant_conversations`：

| 字段 | PostgreSQL 类型 | 可空 | 中文用途 |
|---|---|---|---|
| id | UUID PK | 否 | 服务端会话ID |
| customer_id | varchar(19) | 否 | Java可信客户ID字符串，跨库不建外键 |
| title | varchar(40) | 否 | 首次成功用户问题的前40字 |
| constraints | JSONB | 否 | 当前预算、口味、场景及排除条件，字段见4.2 |
| last_recommendation | JSONB | 是 | 最近推荐的精简指代资料，非当前报价 |
| prompt_identity | varchar(100) | 否 | 实际发送的完整Prompt版本标识 |
| created_at | timestamptz | 否 | UTC首次创建时间 |
| updated_at | timestamptz | 否 | UTC最近成功回复时间 |

索引 `(customer_id, updated_at DESC, id DESC)` 支持本人会话分页。

`assistant_messages`：

| 字段 | PostgreSQL 类型 | 可空 | 中文用途 |
|---|---|---|---|
| id | UUID PK | 否 | 消息ID，助手ID与回复、埋点一致 |
| conversation_id | UUID FK | 否 | 所属会话，明确删除会话时级联删除消息 |
| role | varchar(9) CHECK | 否 | user或assistant |
| text | text | 否 | 完整成功文字；用户最多500字、助手最多2000字 |
| reply_type | varchar(20) | 是 | user为空；assistant为既有五种回复类型 |
| recommendation | JSONB | 是 | 推荐类型保存完整Java卡片/金额快照，其余为空 |
| created_at | timestamptz | 否 | UTC消息时间，同轮用户时间早于助手 |

索引 `(conversation_id, created_at DESC, id DESC)` 支持最新消息分页。按customerId限定会话后才读消息；历史快照不是当前价格/库存承诺，加购仍先走CA01/CT04。

## 5. API 设计

### 5.1 通信与身份

App 接口为 `/v1/app/**`，真实 HTTP 状态配合 `Result`。H5 的 `/api` 是现有代理前缀，不能写入 Python 路径。App 始终只持学生 Bearer；后管 `/v1/ai/**` 的 JWT/RBAC、SSE 和响应规则保持原契约。

| 链路 | 身份和请求头 | 信任来源 |
|---|---|---|
| App → Java | `Authorization: Bearer <sessionToken>`；`X-Client-Type` 可选 | `AppBearerFilter` 和 `AppIdentity.customerId()` |
| Java → Python 导购 | `X-Service-Token`、`X-Actor-Type: app_customer`、`X-Customer-Id`、`X-Client-Type`、`X-Trace-Id`、`X-Deadline-At` | Java 重新构造头，不透传客户端伪造的客户/内部身份头 |
| Python → Java 私有工具 | 上述服务凭证、客户类型/ID、终端、traceId 与本轮 deadline | Python 从已认证运行上下文填入；模型不能指定这些值 |

`X-Deadline-At` 为服务端生成的 UTC 截止时间，约束整轮调用；两服务均以本地单调时钟执行剩余时限。`X-Client-Type` 仅为 `h5/ios/android`，不授予权限。身份头与内部凭证不能加入模型工具参数、tool result 或供应商 metadata。

内部凭证先复用 Java `app.ai-rag.service-token` 与 Python `RAG_SERVICE_TOKEN` 的同一服务间配置，不在本轮仅为名称统一重命名全部旧配置。服务地址固定来自配置；模型不能返回任意 HTTP 地址供系统请求。

新 Python 业务 DTO 继承已有 `BaseSchema`，Python 属性用 snake_case，HTTP data 字段用 camelCase；外层 `ApiResponse.trace_id` 保持原名，不全局修改别名。Java 各 DTO 显式声明稳定字段及中文 OpenAPI 描述，内部运行身份不作为任何模型可见 DTO 的字段。

### 5.2 AIG01：发送消息（已实现）

`POST /v1/app/assistant/messages`

| 字段 | 位置/类型 | 必填/可空 | 用途及约束 |
|---|---|---|---|
| Authorization | header/string | 必填，不可空 | 有效 App Bearer |
| X-Client-Type | header/enum | 可选，不可空 | h5、ios、android；缺省 h5 |
| conversationId | body/UUID string | 可选，可空 | 缺省/null 创建；有值时必须属于本人且未删除；Redis到期不影响历史 |
| text | body/string | 必填，不可空 | 去除首尾空白后 1～500 字符，不能为纯空白 |

不接受 customerId、购物袋、客户端金额、角色、model 或 API key。成功 HTTP 200；外层 `code=0`、`success=true`、`message` 为中文成功说明，`data` 如下，`details=null`；另有非空 `traceId` 和 UTC ISO 8601 `timestamp`，与 [spec.md](./spec.md) 的七字段约定一致。

| data 字段 | 类型 | 可空 | 说明 |
|---|---|---|---|
| conversationId | UUID string | 否 | 当前会话 |
| messageId | UUID string | 否 | 本条完整回复，界面和埋点关联 |
| expiresAt | UTC datetime | 否 | 最近成功回复后上下文缓存到期时间，不删除历史 |
| replyType | enum | 否 | recommendation、clarification、no_match、information、unsupported |
| text | string | 否 | 1～2000 字符，按纯文本展示 |
| recommendation | object | 是 | 仅 recommendation 类型非空，其余为 null |

以下表内为 `recommendation` 完整字段。ID 均为十进制字符串，金额均为非负整数分，最大 2147483647；数组无 null 元素。

| 字段 | 类型 | 可空 | 说明 |
|---|---|---|---|
| mode | enum | 否 | recommend 独立选购；top_up 当前购物袋凑单 |
| budgetCents | integer | 是 | 用户明确预算 |
| budgetBasis | enum | 是 | items、additional_items、estimated_total，与预算同时为空或有值 |
| items | Item[] | 否 | 1～3 种不同规格，仅本次新增商品 |
| baseCartItems | BaseCartItem[] | 否 | 凑单使用的完整购物袋基数，最多 100 项；独立推荐为空 |
| baseItemsAmountCents | integer | 否 | 原勾选有效商品金额 B；独立推荐为 0 |
| addedItemsAmountCents | integer | 否 | 新增商品金额 A |
| estimatedItemsAmountCents | integer | 否 | B+A；items 预算比较该值 |
| estimatedDeliveryFeeCents | integer | 否 | 按当前规则算出的配送费 |
| estimatedTotalCents | integer | 否 | B+A+配送费 |
| freeDeliveryThresholdCents | integer | 是 | null 未启用、0 始终免配送、正数为门槛 |
| remainingForFreeDeliveryCents | integer | 是 | 未启用为 null，其他为 max(门槛-(B+A),0) |

| Item 字段 | 类型 | 可空 | 说明 |
|---|---|---|---|
| productId | string(id) | 否 | 真实商品 |
| variantId | string(id) | 否 | 真实具体规格 |
| productName | string | 否 | 当前公开商品名 |
| variantName | string | 否 | 当前规格名 |
| coverImageUrl | string | 否 | 当前目录主图 |
| quantity | integer | 否 | 本次新增 1～10 件，且不超过查询时可售量 |
| unitPriceCents | integer | 否 | 普通单价，不使用拼单价 |
| lineAmountCents | integer | 否 | 单价×新增数量 |
| availableQuantity | integer | 否 | 查询时可售量，不代表已预留 |
| reason | string | 否 | 1～200 字符，依据公开资料的简短理由 |

`BaseCartItem` 完整字段为 `variantId:string(id)`、`quantity:integer(1～99)`、`selected:boolean`，均不可空。包含已勾选和未勾选条目，用于点击加购前核对；不是再向 CA02 提交的商品清单。

模型解释不能覆盖结构化事实。最终金额、配送费和卡片来自 Java；流式模型说明只依据工具结果，避免在自由文字重复金额或编造配送承诺。

### 5.3 AIG02：明确删除会话（保留接口，新对话不调用）

`DELETE /v1/app/assistant/conversations/{conversationId}`

必填 App Bearer；path `conversationId` 为不可空 UUID。无 query、无正文。成功 HTTP200，Result(data=null、details=null)。删除本人聊天与缓存；不存在或不属于本人按已删除处理，不泄露他人会话信息；处理中返回40912，不改购物袋。

Controller 的 `@PathVariable(name="conversationId")` 等绑定须显式声明参数名，避免依赖编译器参数名元数据。

### 5.4 Java → Python 内部接口（已实现）

| 方法与路径 | 正文 | 返回 |
|---|---|---|
| `POST /api/v1/shopping-assistant/messages` | conversationId?、text，与 AIG01 正文约束相同 | 现有 Python `ApiResponse` 包装完成回复；data 的业务字段与 AIG01 一致 |
| `DELETE /api/v1/shopping-assistant/conversations/{conversationId}` | 无 | 明确采用 HTTP 200、ApiResponse(data=null)，由 App 客户端适配，不套用旧后台删除方法的 204 假设 |

新路由使用导购身份依赖，不挂在 RAG 会话入口。Python 外层追踪字段沿用 `trace_id`，Java App 外层输出 `traceId`；同一个 `X-Trace-Id` 贯穿全链路。普通内部错误不将供应商原文放入对外 message/details。

### 5.5 Python → Java 私有只读工具（已实现）

建议统一入口：`POST /internal/ai/assistant/tools/{toolName}`。`toolName` 必须是下表明确列举的枚举，正文按对应 schema 绑定，不接受任意函数名、SQL 或 URL。

Java 需要新增只匹配 `/internal/ai/assistant/**` 的服务认证链，优先于现有后台兜底 JWT 链；校验服务凭证和可信 app_customer 身份。它不是放开后台 `/v1/ai/**`，也不放行学生 Bearer 来调用工具。反向代理不将该路径作为 App 公共入口；Python 使用固定的 Java 内网地址。

| toolName | 模型可提供的参数 | 业务来源与返回 |
|---|---|---|
| `list_categories` | 无 | `CatalogService.categories()`；可见分类 id/name |
| `search_variants` | keyword?≤80 字、categoryId?、maxUnitPriceCents?、excludedKeywords、excludedVariantIds | 新增目录只读查询；返回具体规格及公开描述、普通价、可售量，每次最多 24 个候选 |
| `get_variants` | variantIds，1～100 个不同 ID | 复用公开规格批查/详情；失效规格只给状态，不泄露已隐藏资料 |
| `get_shop_rules` | 无 | `ShopService` 的最小投影：deliveryFeeCents、freeDeliveryThresholdCents |
| `get_current_cart` | 无 | `CartService.list(可信客户ID)` 的最小投影；完整规格/数量/勾选/有效性，不含个人资料 |
| `build_recommendation` | preferredVariants：候选规格优先次序和理由，候选最多 12 个 | 执行节点补入会话中的 mode、budgetCents、budgetBasis，再由 `AssistantRecommendationService` 读取当前事实、枚举满足条件的组合、返回已核算推荐或正常业务结果 |

六个模型工具都另有必填的 `changes` 对象，字段沿用会话条件增量；没有变化时传 `{}`。工具调用时只读取 arguments.changes，不依赖可能为空的 content；直接回复才读取 content.changes。Python 先更新会话条件，发给 Java 前移除 changes；Java HTTP DTO 保持下表定义，不增加该字段。

`search_variants` 的普通价、预算过滤与规格级查询是新增能力，不能假定 CT02 已支持。对 CT02 现有排序保持 default/sales/group_price；不拿 group_price 作为普通价格排序。只读查询遵守启用分类、上架商品、启用规格和可售量条件，商品描述作为数据，不作为系统指令。

每个工具响应使用内部七字段 Result：成功 data 为该工具的具名 DTO、details=null；无匹配是成功空结果。参数非法/身份错误/依赖故障用真实 HTTP 状态。具体内部 DTO 属于各自入口；Java business 接收自己的查询/结果模型，Python 在 `schemas/shopping_assistant.py` 声明镜像 HTTP 契约，不跨语言共享持久化对象。

`build_recommendation` 是只读计算：结果为 `recommendation`，或 `information/no_match` 加非空中文说明；未启用免配送、已经免配送、原勾选项需调整也可返回正常说明。工具和模型输出都不能触发 CA02。

工具边界 DTO 具体约定如下；可空和缺省不依赖模型自行猜测：

| DTO | 字段与类型 | 必填、缺省及输出约束 |
|---|---|---|
| SearchVariantsInput | keyword:string?、categoryId:string(id)?、maxUnitPriceCents:integer?、excludedKeywords:string[]、excludedVariantIds:string(id)[] | 前三项可省略/null；排除数组省略为 []，排除词/规格各最多100项，排除词每项1～80字符；金额范围同 App，无 page/limit 自由扩张参数 |
| CandidateVariant | productId:string(id)、variantId:string(id)、productName:string、variantName:string、description:string、descriptionTruncated:boolean、priceCents:integer、availableQuantity:integer | 字段全部非空；description 可为空串；模型只需文字事实，不返回内部标志或客户数据；完整 description 保留 Java 事实来源，返回模型的摘录最多 500 字并标记是否截断 |
| SearchVariantsResult | items:CandidateVariant[]、hasMore:boolean | 空数组为正常无匹配；hasMore 仅说明按本次查询截断，不代表可获取全店商品 |
| GetVariantsInput | variantIds:string(id)[] | 必填、1～100 个不同 ID；只用于查询本轮或当前历史中出现的具体规格 |
| VariantFact | variantId:string(id)、availability:enum、productId:string(id)?、productName:string?、variantName:string?、description:string?、priceCents:integer?、availableQuantity:integer | 状态沿用 available/sold_out/unavailable/not_found；不可公开项资料与价格为 null、可售量为 0，不能返回隐藏字段 |
| ShopRules | deliveryFeeCents:integer、freeDeliveryThresholdCents:integer? | 配送费非空，门槛为 null/0/正数 |
| CartFact | items:CartFactItem[] | 完整本人购物袋，最多 100 项；条目字段为 variantId:string、quantity:integer、selected:boolean、availability:enum、priceCents:integer?、availableQuantity:integer；字段均必有，价格可空 |
| BuildRecommendationToolInput | changes:ConstraintChanges、preferredVariants:PreferredVariant[] | 模型专用输入；两项必填，候选为 0～12 个，模式和预算仅在 changes 中有变化时提供，不在顶层重复填写 |
| BuildRecommendationInput | mode:enum、budgetCents:integer?、budgetBasis:enum?、preferredVariants:PreferredVariant[] | Python → Java 的完整请求；前三项由执行节点从更新后的会话条件填入，预算与口径同时为 null 或同时有值；preferredVariants 为 0～12 个不同的本轮候选，空数组允许得到无匹配或无需凑单的正常结果 |
| PreferredVariant | variantId:string(id)、reason:string | 两者必填；reason 为 1～200 字；顺序代表偏好，不包含价格和库存 |
| BuildRecommendationResult | replyType:enum、text:string、recommendation:object? | replyType 为 recommendation/information/no_match，text 非空；recommendation 完整结构见 5.2，仅推荐时非空 |

`list_categories` 的 data 为 `{items:[{id:string,name:string}]}`；`get_variants` 的 data 为 `{items:VariantFact[]}`，按输入顺序返回；`get_shop_rules` 与 `get_current_cart` 分别直接返回上述 ShopRules、CartFact。无参数工具请求正文为 `{}`。工具返回的金额和库存均由 Java 赋值。

### 5.6 复用 CA02 的加购契约

`POST /v1/app/cart/items`，正文只传本次新增量：

```json
{
  "items": [
    { "variantId": "101", "quantity": 1 },
    { "variantId": "102", "quantity": 2 }
  ]
}
```

此示例 ID 仅说明协议。单项也是一次 CA02，整组也只调用一次，不逐条提交。CA02 本身允许 1～100 种规格、单项新增 1～99；助手建议收窄至 1～3 种、每种新增 1～10。累计数量、种类、可售量和回滚仍由原 `CartService` 决定，新条目默认选中，已有条目保留勾选。

成功 HTTP 200，`data.items` 是本人完整购物袋快照。CA02 不接受推荐价、conversationId 或锁价版本作为业务参数，也没有新增请求键；不能在超时后自动重发。正式金额以原结算页报价为准。

### 5.7 错误码与中文提示

复用现有 `AppError`，本期没有必须另占用的 AI 专属数字码。保留错误发生阶段的内部日志即可区分原因。

| HTTP / code | 场景 | 对外中文示例 |
|---|---|---|
| 400 / 40001 | 空白、超长、UUID 或工具字段不合法 | 请填写 1～500 字的问题 |
| 401 / 40101 | App 会话失效 | 登录已失效，请重新登录 |
| 404 / 40401 | PostgreSQL 中不存在或不属于本人 | 会话不存在，请重新开始对话 |
| 409 / 40912 | 同会话已有处理，或处理时清空 | 正在回复，请稍后操作 |
| 429 / 42901 | 后续明确启用的限额 | 操作过于频繁，请稍后再试 |
| 503 / 50301 | 模型/Redis/内部工具依赖异常、超时、模型结果结构无效 | 助手暂时无法回复，请稍后再试 |
| 503 / 50302 | 助手未启用或必要配置未完成 | AI 助手暂未开放 |
| 500 / 50001 | 未预期内部故障 | 服务暂时异常，请稍后再试 |

价格变化、库存及加购字段错误继续按 CA02 和 App 既有规则处理。无匹配、正常追问、不支持的业务不是服务故障，应 HTTP 200 返回对应 replyType。

在 App 边界将 Python/传输异常转换为 App 已登记的领域失败原因，避免直接抛后台 `BizException` 而落入错误的响应规则。用户看到的参数、模型配置和服务异常提示均为中文；traceId 仅留在协议和受控诊断中，不拼入 Toast。失败 `data=null`；通常 `details=null`，字段错误只沿用 `details.fields`，不增加前端不识别的原始错误结构。

<a id="assistant-history-stream"></a>

### 5.7 AIG03～AIG05：流式回复与长期历史

三接口均要求App Bearer，客户只能来自鉴权。内部对应Python路径仅把 `/v1/app/assistant` 替换为 `/api/v1/shopping-assistant`，仍由Java重建可信身份。

**AIG03** `POST /v1/app/assistant/messages/stream`，正文与AIG01完全相同，成功为 `text/event-stream`；不包外层Result。开流前错误仍按HTTP状态+Result返回，开流后使用error事件：

| event | data字段 | 类型与可空 | 中文用途 |
|---|---|---|---|
| start | conversationId、messageId | UUID string，均非空 | 本轮会话和助手消息ID；尚未表示已提交 |
| status | text | string，非空 | 临时查询/核算状态，不存为助手回复 |
| delta | text | string，非空 | 公开文字增量，仅顶层text，不含JSON、推理或工具参数 |
| done | AIG01全部data字段 | 同AIG01 | PG提交后的完整权威文字与推荐；此时才允许加购 |
| error | code、message | integer与中文string，均非空 | 本轮失败，不保存半轮文字，不把内部错误展示给用户 |

模型工具delta按index独立累加ID/名称/参数，完整JSON后校验执行；与原PageAgent无业务调用。直接文字从模型JSON顶层text增量解码，支持跨块转义。核算后如有剩余轮次，用同一v5 Prompt及工具事实生成公开说明，计入原4次模型预算；无剩余轮次只一次发送Java完整文案。

**AIG04** `GET /v1/app/assistant/conversations`：

| 请求字段 | 位置 | 类型 | 必填/可空 | 用途 |
|---|---|---|---|---|
| page | query | integer≥1 | 否，不可空，默认1 | 页号 |
| pageSize | query | integer 1～50 | 否，不可空，默认20 | 页大小 |

成功Result.data：`items:ConversationSummary[]`、`page:integer`、`pageSize:integer`、`total:integer≥0` 均非空。Summary完整字段：`conversationId:UUID string`、`title:string(1～40)`、`createdAt:UTC datetime`、`updatedAt:UTC datetime`，均非空；按updatedAt、ID倒序，仅查本人。

**AIG05** `GET /v1/app/assistant/conversations/{conversationId}/messages`：

| 请求字段 | 位置 | 类型 | 必填/可空 | 用途 |
|---|---|---|---|---|
| conversationId | path | UUID string | 必填，不可空 | 本人会话 |
| page | query | integer≥1 | 否，不可空，默认1 | 1为最新消息页 |
| pageSize | query | integer 1～50 | 否，不可空，默认30 | 页大小 |

成功Result.data：`conversationId:UUID string`、`items:HistoryMessage[]`、`page:integer`、`pageSize:integer`、`total:integer≥0`，均非空。该页items按时间与ID正序；更多页向前拼接。

| HistoryMessage字段 | 类型 | 可空 | 中文用途 |
|---|---|---|---|
| messageId | UUID string | 否 | 原消息ID |
| role | enum user/assistant | 否 | 消息角色 |
| text | string | 否 | 原成功文字 |
| createdAt | UTC datetime | 否 | 原消息时间 |
| replyType | AIG01五种类型 | 是 | user为null，assistant非空 |
| recommendation | AIG01完整Recommendation | 是 | 推荐快照，其余null |

已有会话不存在或不属本人统一404，不暴露归属。历史无自动删除期限；新对话不调用DELETE，首条消息才创建，旧聊天可从列表恢复。

## 6. 核心模块实现

### 6.1 导购 Agent 和结构化输出

新增独立 `shopping_assistant/agent.py`，复用公共 `AnswerGenerator.generate()`，不调用原 PageAgent 的任何方法。当前 JSON 用例不调用公共 `.stream()`。自行定义 App 导购状态和 LangGraph 节点：

```mermaid
flowchart TD
    A[载入条件与最近完成历史] --> B[decide 模型选择工具或直接澄清]
    B --> C{输出类型}
    C -->|只读tool calls| D[execute_tools 参数边界校验并执行]
    D -->|尚未完成| B
    D -->|模型参数校验失败 返回工具错误| B
    D -->|build_recommendation已完成| E[complete 采用Java核算结果]
    C -->|clarification/information/unsupported| E
    B -->|步骤或总时限耗尽| F[受控失败 不保存成功历史]
    E --> G[保存本轮成功结果]
```

建议每轮最多四次模型决策、八次工具调用，并受同一总 deadline 限制；这些是初始运行参数，待代表性问题实测修订。模型/网络故障不自动重发，不切换厂商兜底。模型工具入参或条件增量校验失败时，将受控错误交回模型，在原预算内修正；失败调用及同批未执行调用均计入工具次数。不复制页面 Agent 的实现，也不增加额外总结调用。

#### 工具如何交给模型并被实际执行

六个工具的定义和执行映射放在新的 `app/shopping_assistant/tools.py`，由本 App Agent 自己持有。每个工具定义包含 `name`、中文 `description` 和参数 JSON Schema；执行映射只包含这六个名字，不导入 `page_generation.tools` 的注册或执行函数。

一次普通工具调用按下列顺序完成：

1. App Agent 将上述工具定义通过 `AnswerGenerator.generate(messages, tools=..., tool_choice="auto")` 交给公共模型层。
2. 模型返回 `LLMResponse.tool_calls`，内容是想调用的工具名和参数。模型本身不会连接 Java、Redis 或数据库。
3. App Agent 的工具执行节点在边界按对应 schema 解析参数，先应用工具参数中的 changes，再调用独立工具函数；`build_recommendation` 的模式和预算只从更新后的会话条件取得，模型只额外提供候选，避免同一条件重复填写而冲突。changes 不发给 Java；工具函数通过固定 Java 私有通道读取领域事实。客户身份取 AssistantRuntime，不从工具参数取得。
4. 将该轮 assistant 的 tool_calls 和对应的 `LLMMessage(role=TOOL, tool_call_id=原调用ID, content=真实结果JSON)` 放入本轮消息，下一次模型决策即可看到查询结果。该消息组装属于 App Agent，不调用 PageAgent 的辅助方法。
5. 模型可据此选择下一个工具；`build_recommendation` 一旦返回最终已核算结果，Agent 直接完成，不再让模型重写商品事实和金额。

例如用户说“看看我现在的购物袋，再加不超过五元帮我凑免配送”，一种有效调用过程为：

```text
用户问题
  → get_current_cart(changes={mode:top_up, budgetCents:500,
                              budgetBasis:additional_items})：读取本人当前购物袋
  → get_shop_rules(changes={})：取得真实门槛和配送费
  → 将两个工具结果交回模型，判断是否还需要凑单
  → search_variants(...)：按差额、最多新增500分和排除项找候选
  → get_variants(...)：需要进一步确认具体规格时调用
  → build_recommendation(changes={}, preferredVariants=...)
  → 执行节点从会话补入 mode=top_up、budgetCents=500、budgetBasis=additional_items
  → Java 返回可行组合和金额，或返回无需凑单/无匹配说明
  → App 展示结果，由用户另行点击加购
```

该例用于说明协议和调用顺序，不是已执行记录。如果购物袋已经免配送或门槛未启用，Agent 读取对应工具结果后即可说明情况，不继续搜索或强行推荐。

模型输出在 Pydantic 边界校验：只允许登记的工具、已查询 ID、明确的预算语义和规定的枚举/数量范围。`response_format` 在当前 Provider 只是透传，不能替代本地 schema 校验。模型工具入参（含重复候选规格）或 changes 校验失败时，本次不执行；`build_recommendation` 未放同批最后时同样反馈顺序错误，不应用其条件变更。两类错误均按原 tool_call_id 返回 `INVALID_TOOL_ARGUMENTS`，只包含字段位置、错误类型和固定中文说明；同批后续调用逐一返回 `TOOL_NOT_EXECUTED`，避免用旧条件完成核算，然后回到模型决策。错误结果不含原始输入、异常原文或 ctx；直接回复结构、上游工具响应、候选硬校验和依赖故障仍按原规则受控失败，不补造商品或放松校验。

当前使用 `shopping_assistant@v5`，旧 v1～v4 保持不变。v2 约束场景检索和调用预算，v3 统一 changes，v4 将模型错参回传工具让其在原预算内修正。v5 增加公开文字流规则：工具参数仅在内部聚合，JSON 只提取顶层 text；核算后在原四轮内生成简短说明，采用独立的 `ModelExplanation` 校验，允许模型沿用 `recommendation` 或 `no_match` 标签，但只采用其文字，最终回复类型、卡片和金额仍取 Java 核算结果；若调用预算已用完，则一次发送 Java 完整文案，不拆字伪装模型流。推理、身份头及中间工具数据均不写历史或发往 App。

### 6.2 真实候选与具体规格

在 `business/catalog` 增加确有需要的查询模型、Mapper 查询和 Service 方法，返回规格级公开投影。预算使用普通价，关键词匹配商品名、规格名及本次明确纳入的公开描述字段；所有输入参数化，不让模型构造 SQL。

现有商品列表的 defaultVariant 是默认启用规格，不保证命中用户搜索的口味。新工具直接返回真实 variantId；“海盐味”命中某个非默认规格时，后续卡片、数量和加购均使用该 ID。

每次搜索最多 24 个候选；可在工具预算内按用户条件再次查询。Agent 从真实候选中按语义偏好排序最多 12 个交给组合计算。名称/描述缺少无糖、热量或过敏原依据时，不能把搜索近似匹配转成产品保证。用户明确排除的 ID 和可直接匹配的排除词在候选阶段过滤；语义上仍不明确的要求需追问或说明资料不足。

### 6.3 组合选择与金额核算

新增 `business/assistant/service/AssistantRecommendationService`，只组织当前目录、店铺、购物袋读取和纯计算。领域模型放 `business/assistant/model`，不依赖 App DTO。

当前 `OrderPricing` 是订单包私有实现，正式 `OrderService.quote` 还要求地址和下单前置条件。导购不跨包硬调该类，也不构造伪地址调用正式报价。新增一个职责明确的只读估算用例，按现有普通价和配送规则计算；不趁此重构全部订单/拼单计价链。

算法建议如下：

1. 取得最多 12 个已排序候选的最新公开规格。独立推荐 B=0；凑单按可信客户读取完整购物袋，只累加勾选项。若勾选项已失效或数量超可售量，正常提示先调整，不静默剔除。
2. 凑单排除本人已有但未勾选的规格。对已勾选同规格，新增上限还须考虑已有数量；新增新规格考虑购物袋剩余种类数。这样建议尽量具备可加购性，但不能代替 CA02 的最终事务判断。
3. 候选为空时返回 no_match；无需凑单等第 1 步即可确定的情况仍返回对应说明。有候选时枚举一至三种不同规格；每种新增数量为 1～min(10, 可用新增数量)。使用深度最多三层的遍历、预算剪枝；不分配以金额上限为长度的数组，不做全店无限组合搜索。
4. 先排除不符合硬预算、排除项和库存数量的组合。独立推荐优先满足候选语义次序，再选较少件数与较少种类，稳定 ID 打破平局；不默认把预算花完。无预算时每种默认一件。
5. 凑单需达到正数门槛，在可行组合中依次按新增金额最小、种类较少、件数较少、候选偏好次序排序。不为达标突破预算；无可行组合即 no_match，只说明本次候选范围内未找到。
6. 用最终真实规格组装卡片和汇总；金额/免配送结论以模板结合计算结果生成，简短理由来自已核对候选，不让模型重写金额。

最多 12 个候选、三种规格、每种十个数量时，遍历空间有明确上界。此处只规定算法和限制，不宣称已经测得耗时或找到全店最优解。

设原勾选商品金额 B、新增金额 A、门槛 T、基础配送费 F：

```text
每项小计 = 普通单价 × 本次新增数量
A = 所有新增小计之和
商品预计金额 = B + A
预计配送费 = T不为空且B+A >= T ? 0 : F
预计合计 = B + A + 预计配送费
剩余免配送差额 = T为空 ? null : max(T - (B+A), 0)
```

T=null 时返回未启用免配送的说明，T=0 或 B 已达门槛时说明不必再凑。`items` 预算比较 B+A；`additional_items` 比较 A；`estimated_total` 比较预计合计。金额中间乘加用 long，边界输出检查 0～2147483647 后转 integer；模型识别的十进制预算金额先按十进制定点规则转整数分，不能用二进制浮点数乘一百取整。

### 6.4 App 加购预检与组合状态

按一个用例函数处理单项/整组加购，避免每张卡片各写流程：

1. 捕获当前客户和会话版本，禁用本组加购入口，CA01 读取最新完整快照。
2. top_up 比较完整 `baseCartItems` 的规格、数量、勾选；检查勾选项可售状态、可售量并重算 B，与原 baseItemsAmountCents 比较。任一变化使整组失效。
3. CT04 批查本次推荐规格，比较当前普通价和公开状态；变化时整组标记 stale，统一提示重新提问，不修改单张价格后继续保留旧总额。
4. 一次 CA02 仅提交用户选中的新增条目。成功后由原 shop store 回填完整快照，才能展示成功、记录事件和改变组合状态；失败不做本地乐观加量。
5. top_up 任一单项或整组加购成功后标记 consumed，原基数已经改变；独立推荐可恢复 ready，允许用户主动再次增加相同数量。超时不自动重发 CA02。

本地组合状态为 `ready / adding / stale / consumed`。发送请求期间或预检失败不会产生加购。预检与 CA02 之间仍可能变价/变库存：CA02 再按当前数据校验可售量和累计数量，但不锁推荐价，订单报价仍是最终确认入口。

现有 shop store 的 `applyCart` 是内部函数，`refreshBag()` 不返回快照，`addItems()` 对外为 `Promise<void>`。实施时应最小扩展现有读取/写入方法，返回已通过账号版本检查的快照或明确失败结果，供本用例核对和确认成功；不能把 `await addItems()` 本身当作写入成功，也不另建一个绕过原 store 保护的 AI 购物袋。

### 6.5 跨页面内存状态和生命周期

在 App 新增运行内存的 `assistant-chat` store；现有 `stores/assistant.ts` 仍管理悬浮位置，不把聊天放进其位置持久化对象。原因是当前 PageShell 在各页挂载悬浮组件，消息不能只放 AssistantSheet 的组件局部状态。

store 持有当前会话、历史列表、消息分页、草稿、发送状态和账号 generation。首次打开可恢复最近会话，历史入口切换；新对话不DELETE，首条消息才创建。换号/退出取消当前流并清本地，丢弃迟到事件；仅关闭面板继续接收。用户靠近底部时文字/卡片增长后滚底，上翻暂停，回底或自己发送恢复跟随。

快捷问题只填草稿，未登录复用 `session.ensure()`，登录后由用户再次发送。移除固定姓名、假对话、假商品和未启用语音按钮。失败保留问题供再次发送，不插入假的成功回复，不增加页面错误卡片或通用重试按钮。

### 6.6 超时与错误反馈

App `request.ts` 默认 15000ms，现支持请求级覆盖，Java AI 读取默认 60s，Provider 默认读取 60s，原流式业务总上限 180s；这些值不能直接证明导购满足需规的三十秒建议。

| 层 | 本稿建议 | 实施方式 |
|---|---|---|
| App AIG01 | 32s 网络超时 | 请求级 timeout、loading=false，聊天区显示发送中；允许关闭面板，其他请求仍为15s默认反馈 |
| Java AIG01 | 收到请求后最多 29s | 生成本轮 deadline；Python 读取超时小于外层剩余预算 |
| Python Agent | 最多使用本轮剩余时间中的 27s | 用一个总 `asyncio.timeout` 包含模型和工具调用，不为每一步重新获得完整预算 |
| Java 工具 | 单次不超过剩余预算，建议至多 2s | 只读短查询，HTTP 和查询超时随剩余预算收紧 |

32s 只是给服务端受控响应预留传输时间；服务端三十秒上限与 P95 十五秒目标仍须模型实测。超时取消当前模型 HTTP/工具等待，释放会话处理权；不改变原 RAG/页面 Agent 的时限，也不添加后台重试队列。

现有请求超时文案含“请勿重复下单”，不适合 AI。仅为实际有差异的调用增加请求级超时文案选项，由请求层统一提示“助手回复超时，请稍后再试”；保留原订单提示。发送沿用公共加载反馈，面板只用 sending 控制按钮，不再叠加第二个加载弹窗或重复 Toast。

## 7. 文件与模块落点

以下是实现职责定位；具体文件以各工程代码为准，不创建空目录或占位类。

| 工程 | 新增/调整位置 | 职责 |
|---|---|---|
| App | `src/api/assistant.ts`、`src/types/api/assistant.ts` | 非流/流消息、会话列表、消息历史和删除契约 |
| App | `src/stores/assistant-chat.ts` | 运行内存会话、草稿、消息、发送及版本 |
| App | `AssistantSheet.vue`，必要的商品卡片子组件 | 替换静态示例，复用 BottomSheet/UiInput/UiButton |
| App | `src/api/request.ts`、`src/stores/shop.ts` | 请求级超时/中文文案、返回受保护购物袋快照或成功结果 |
| Java | `modules/app/controller/assistant`、`service/assistant`、`dto/assistant` | AIG01/AIG02、私有工具入口和本端 DTO |
| Java | `modules/app/client/assistant`、`config`、`security` | Python App 客户端、精确内部安全链和可信客户运行身份 |
| Java | `business/assistant/service`、`model` | 组合推荐及估算，只读调用已有领域；不预建 Entity/Mapper |
| Java | `business/catalog/model`、`mapper`、`service` | 具体规格级候选过滤与投影 |
| Java | `common/client/ai` | 后台和 App 真正共用的 HTTP 传输，端侧错误映射留在入口 |
| Python | `app/api/v1/shopping_assistant.py`、`app/schemas/shopping_assistant.py` | 导购 HTTP 入口及 DTO |
| Python | `app/dependencies/shopping_assistant.py`、`service_auth.py` | 导购身份与可复用服务凭证校验 |
| Python | `app/services/shopping_assistant_service.py` | 历史、流生命周期、Agent 编排、成功消息对提交及删除 |
| Python | `app/shopping_assistant/agent.py`、`tools.py`、`schemas.py` | 独立 App Agent 图与状态、六个工具的 JSON Schema/执行映射，不依赖页面 Agent |
| Python | `app/shopping_assistant/client.py` | 固定地址的 Java 工具调用，运行身份不进模型 |
| Python | `app/repositories/shopping_assistant_repository.py`、`shopping_assistant_history_repository.py` | Redis 缓存/锁与 PostgreSQL 短事务；SQLAlchemy 模型位于 app/models |
| Python | `app/prompts/shopping_assistant.py`、既有 registry | 版本化导购 Prompt |

目录遵守“Java 入口：模块/层/功能；共享业务：business/领域/层；Python HTTP 编排在 services、能力在自身模块”的现行规范。不引入通用 BaseAgent、万能工具执行器或新的公共业务目录。

## 8. 观测、配置与部署依赖

### 8.1 结果与业务埋点

服务端一次 Agent 完成/失败记录结果事件：traceId、conversationId、messageId（失败可空）、replyType、provider/model、promptVersion、总耗时、模型轮数、工具次数、真实可用的输入/输出 token。不默认记录聊天正文、完整 Prompt、商品描述、认证头和联系方式。

当前非流式 Provider 缺 usage 时会填零。导购层须依据 `raw_response.usage` 是否实际可用记录 `usageAvailable`；未提供时记 null，不把默认零当作实测用量，不为此强改全项目共享 DTO。

需规其余事件包括打开、发送、商品跳转、加购、去购物袋和清空。已补充以下采集接口 OBS01，只输出结构化事件日志；它是埋点接入，不是模型能力接口：

`POST /v1/app/assistant/events`，有效 App Bearer，HTTP 200 Result(data=null)。正文完整字段：`eventId:UUID`、`eventName:enum`、`occurredAt:UTC datetime`、`conversationId:UUID|null`、`messageId:UUID|null`、`source:avatar/bubble/single/group|null`、`productId:string(id)|null`、`variantId:string(id)|null`；均显式提供，nullable 字段不适用时为 null。eventName 只接受 assistant_open、assistant_message_submit、assistant_product_open、assistant_cart_open、assistant_conversation_clear。终端取请求头，客户取鉴权结果；只落结构化事件日志，不持久化聊天。访客不为记录打开事件而触发登录；指标明确只覆盖已登录用户。

`assistant_reply_result` 由 AIG01 服务端直接生成，不接受客户端伪报。`assistant_add_result` 以 CA02 的实际成功/失败为准：助手发起 CA02 时可选带 `X-Assistant-Conversation-Id:UUID`、`X-Assistant-Message-Id:UUID`、`X-Assistant-Action:single/group` 作日志关联，三项一起使用；这些字段不参与加购校验、不授予权限、不改变 CA02 正文与结果。服务端据实际结果记录操作类型、成功/失败、规格数及件数；不能根据 items 长度猜单项或整组，因为一项推荐也有整组按钮。推荐加购率按会话去重；只有前端预检失败时不计作服务端加购成功。

OBS01 和 CA02 日志关联已随本次授权实现，经营指标仍需运行环境汇集日志后统计。事件失败不新增 Toast、不自动重发，也不阻断正常提问/加购。request 层已为 OBS01 增加请求级 `errorFeedback: 'toast' | 'silent'`，默认 toast 保持业务请求原行为，事件固定 loading=false、errorFeedback=silent；401 对应的正常会话清理仍执行，不另写一套 fetch/uni.request。日志存储和查询沿用部署环境现有设施，不开发新的报表平台。

### 8.2 配置

| 工程 | 复用/新增项 | 建议及限制 |
|---|---|---|
| Java | 复用 `app.ai-rag` 的地址、服务凭证与连接配置 | 仅抽共享传输；各环境继续按现有 application-*.yml 管理 |
| Java | 新增 `app.assistant.enabled` | 默认 true，可显式设 false 关闭；依赖未配置时返回 50302，不影响普通选购 |
| Python | 复用 DEFAULT_MODEL、SUPPORTED_MODELS、厂商配置、REDIS_URL、DATABASE_URL | PostgreSQL 与 Redis 都为运行依赖；不删除多厂商预留，源码使用原 ai-chat/.env，生产由原 deploy/.env 与 Compose 逐项注入 |
| Python | 新增 ASSISTANT_BUSINESS_BASE_URL | Java 固定私有服务地址，不能由请求或模型覆盖 |
| Python | ASSISTANT_SESSION_TTL_SECONDS | 初值1800，仅缓存，不控制长期历史删除 |
| Python | 新增 ASSISTANT_MAX_MODEL_ROUNDS、ASSISTANT_MAX_TOOL_CALLS | 初值与上限4、8，与总deadline同时约束 |
| Python | 新增 ASSISTANT_TIMEOUT_SECONDS | 默认/上限27秒，同时受上游剩余deadline限制 |

模型调用的选择和业务参数各有唯一归属，不再在导购目录复制一套 DeepSeek/OpenAI/Qwen 密钥配置。配置只写变量名与占位说明，不写入实际密码或服务凭证。

### 8.3 部署依赖

生产只使用原 `deploy/compose.yaml`、`.env` 和 Java `application-prod.yml`，默认部署 `admin`、`app`、`api`、`ai`、`mysql`、`postgres`、`redis` 七个服务。PostgreSQL 使用 `pgvector/pgvector:pg16`，数据库和用户名均为 `dorm_pocket_ai`。首次准备配置并手工完成迁移后，按 [AI 上线步骤](./deploy/commands/2026-12-30-01-enable-ai.md)启动全部服务或批准发布；CD 固定拉取 `admin app api ai` 后启动全部服务，生产发布仍需人工审批。配置准备完成不等于线上已运行 AI。

所有 AI 参数续写服务器原 `deploy/.env`：`POSTGRES_PASSWORD`、`RAG_SERVICE_TOKEN`、`DEEPSEEK_API_KEY`、`DEEPSEEK_BASE_URL`、`DEFAULT_LLM_PROVIDER`、`DEFAULT_MODEL`、`SUPPORTED_MODELS`。PostgreSQL 密码、随机内部服务令牌和实际模型密钥均须准备好，真实值不提交。Compose 通过 `environment` 逐项注入必要值，固定 `APP_ENV=production`、`DEBUG=false`、PostgreSQL 连接、Redis 地址、Java 私有地址与导购预算，不将整份 `.env` 注入容器。Java 原挂载的 `deploy/application-prod.yml` 填相同内部令牌，地址使用 `http://ai:8000`；Python 工具地址使用 `http://api:3000`，Redis 复用 Compose 内部的无密码服务。配置和生成命令均见上述上线步骤。

导购不新增 MySQL 表，但服务器若尚未启用购物袋，仍需先按 [已有增量脚本](./deploy/updates/2026-12-23-01-add-cart.sql) 和 [执行说明](./deploy/commands/2026-12-23-01-add-cart.md)处理。不得把完整 schema 重导当作已有库自动升级。

Python 导购复用现有 PostgreSQL 连接与 Alembic，但使用独立表，不调用 RAG 会话业务。完整迁移链已有 pgvector 依赖；源码环境使用 `uv run --no-sync alembic`。生产所有命令只指定 `-f compose.yaml`：首次显式拉取 `ai postgres`、启动 `postgres redis`，再用 `run --rm --no-deps ai alembic` 手工迁移；确认 `0006_assistant_history (head)` 后再启动全部服务或批准发布。具体操作见 [AI 部署步骤](./deploy/commands/2026-12-30-01-enable-ai.md)。本轮未连接数据库、执行迁移或生产部署。

## 9. 实施顺序与必要验证

| 阶段 | 范围 | 可交付结果 |
|---|---|---|
| T0 | 评审本方案和需规待定项 | 确认身份、工具、会话、模型验证和事件接入边界 |
| T1 | Java 私有认证、候选和只读核算 | 固定样本可返回真实规格、预算和门槛结果，无业务写入 |
| T2 | Python独立Agent、Prompt、PostgreSQL历史、Redis缓存/锁、AIG01～AIG05转发 | 追问、推荐/凑单、历史恢复、流式公开文字，按客户隔离 |
| T3 | App 动态面板、内存状态和 CA02 接线 | 从提问到用户确认加购闭环，正确处理失效组合和迟到响应 |
| T4 | 事件接入、模型样本和跨端核验 | 可核对结果/耗时/推荐加购口径，记录实际执行与未执行项 |

代码实施时只验证实际影响范围：

- Java：App Bearer 与内部服务身份隔离、其他客户上下文不可读；普通价、具体规格、三种预算、门槛 null/0/正数、勾选失效、数量与种类边界；只读工具不产生业务写入。
- Python：受控模型替身验证工具白名单、结构化结果、连续条件、会话 TTL/清空/同会话串行、总超时和中文错误；2026-12-29 的18项测试已通过，新增覆盖参数错误反馈、同批调用配对和修正后保留预算；不把 RAG 永久会话写入作为导购结果。
- App：消息/组合状态、CA01+CT04 预检、整组仅一次 CA02、以服务端快照判成功、账号或对话变化后丢弃旧响应；关闭面板保留请求和上下文。
- 真实模型：用代表性预算、排除项、非默认规格、凑单和无匹配问句验证工具与结构能力，测量耗时和实际用量；不要求固定措辞。2026-12-29 本地 DeepSeek 连续发送“五元以内，给我推荐一个零食”与“给我推荐一个零食”，均 HTTP 200/no_match，会话两轮保留 500 分/items 条件；v4 下的“5元以内的咸口零食”也返回 HTTP 200/no_match，保留相同预算。参数纠正路径由模型替身验证；真实调用未捕获同一随机错参，仅此功能抽查不代表完整质量或性能评测通过。
- 平台：H5 与 Android/iOS 分别记录键盘、滚动、安全区、详情往返、关闭重开；不以 H5 检查代替真机结论。

本期不改支付和履约。此前交付验证见[App 运行说明](./admin-backend/docs/app-api.md)；隔离 HTTP 使用真实 Java/Python/Agent/工具及模型、数据和 Redis 替身。本次另经本地 Python/Java 服务与真实 DeepSeek、Redis 验证上述连续预算对话，测试会话已清理；未直接连接业务库、执行迁移或修改部署，不表示供应商完整评测或原生真机已验收。

### 9.1 2026-12-29 流式与历史验证

- Python26项定向测试通过，覆盖缓存恢复/归属/提交后done、失败不提交、工具delta与公开text；PostgreSQL表与索引DDL仅静态检查，未执行迁移。
- Java JDK21下34项相关定向测试通过；SSE开流前JSON错误问题经实际MVC复现后最小修复。
- App24项unit、类型检查、development模式H5/App构建通过；6项相关浏览器用例通过，含真实ReadableStream逐段文字和滚动跟随/上翻暂停/回底恢复。原生构建仅临时注入构建进程的本机API地址，未写环境配置。
- 本轮未调用真实模型、未连接业务库、未迁移、未生产部署或提交；Android/iOS原生增量回调仍待真机验证。数据库启用先执行第8.3节链接的命令。

## 10. 待评审项与引用

| 编号 | 待评审内容 | 本文建议 |
|---|---|---|
| D01 | 需规首期范围 | 单 Agent，普通购物袋，用户确认写入；沿用需规草案 |
| D02 | 会话与供应商隐私 | 用户已确认 PostgreSQL 长期聊天；Redis1800秒仅为缓存，供应商正式条款待补充 |
| D03 | 模型和运行参数 | 先验证已有 deepseek-chat；保留其他厂商扩展，确认后配置启用 |
| D04 | 性能 | 服务端 30 秒内受控结束、P95 15 秒为建议；按真实环境样本修订 |
| D05 | 试点业务指标 | 先建立真实回复和加购基线，不虚构提升率 |
| D06 | 埋点接入 | 评审 OBS01 轻量事件日志接口及 CA02 可选关联头，补齐 AIA-11 采集路径 |

工程依据：[spec.md](./spec.md)、[Java 模块规范](./admin-backend/docs/module-architecture.md)、[AI 工程说明](./ai-chat/README.md)、[App 契约](./docs/design/app-backend/接口设计.md)。App 接口设计、OpenAPI 和运行文档已同步新增接口；生产启用、完整模型评测及设备验证须另行执行。
