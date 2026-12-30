# App 导购 Agent 实施计划

> **For agentic workers:** Use superpowers:subagent-driven-development to execute the tasks below. Keep the existing App feature branch and preserve pending documentation changes.

**Goal:** 完成 App 独立导购 Agent、Java 消息/只读工具接口及真实面板接线，用户确认后复用 CA02 加购。

**Architecture:** App opaque Bearer → Java App 入口 → Python 独立 ShoppingAssistantAgent → Java 私有只读工具。真实商品、价格、库存和预算由 Java 提供，Python 复用公共模型调用，不调用原页面 Agent。Redis 保存短会话，前端只保存运行内存。

**Tech Stack:** 现有 Java 21/Spring Boot、Python/FastAPI/Pydantic/LangGraph、Redis、uni-app/Vue/Pinia，不新增框架。

**Spec:** [技术设计 V0.2](../../../寝口袋_AI导购助手技术设计文档.md)、[AI 需规](../../../寝口袋_AI导购助手需求规格说明书.md)。

## 全局约束与本轮决定

- 工作分支为已有 `feature/ai-development`；根目录有本次需规/技术设计待提交修改，继续在当前工作区实现，避免遗漏这些修改。不另建工作树或更换分支。
- 用户已授权按设计开发和联调。会话 TTL 1800 秒、四次模型决策/八次工具调用为可配置初值；隐私条款和性能实测不能描述为完成。
- 不提交/推送/部署，不访问业务库，不调用付费模型；联调用隔离服务及模型替身，最后注明真实模型/真机边界。
- 新文件 UTF-8 无 BOM、LF；修改文件先保留原编码和换行，不全库格式化。
- 只做实际影响范围必要测试；不用原 PageAgent 的方法、工具、状态或工作区，不改 RAG 的业务语义。
- 不新增 SQL 表/迁移。复用现有购物袋原子事务与快照回填，金额整数分、业务 ID 字符串。
- 外部 AIG01/AIG02/OBS01 为 `/v1/app/assistant/messages`、`/conversations/{conversationId}`、`/events`；普通 Result 和真实 HTTP 错误。
- Python 对应 `/api/v1/shopping-assistant/messages`、`/conversations/{conversationId}`；ApiResponse 外层 `trace_id`，data 为 camelCase。
- 服务身份头：X-Service-Token、X-Actor-Type=app_customer、X-Customer-Id、X-Client-Type、X-Trace-Id、X-Deadline-At（UTC ISO）。模型参数不得包含客户身份、凭证或 URL。
- 六工具与模型参数按技术设计 5.5：list_categories/search_variants/get_variants/get_shop_rules/get_current_cart/build_recommendation；Java endpoint `/internal/ai/assistant/tools/{toolName}`，内部七字段 Result。
- 建议总预算 Java 29s、Python不超过27s且不超过剩余截止时间、App32s。其他请求超时和原后台/页面 Agent 保持原语义。
- Python 故障 HTTP/code 按 AppError 可映射：400/40001、404/40401、409/40912、503/50301；内部服务身份失败不可伪装 App 401 导致登出。

## Task 1：Java 事实、核算及接口

**Files:** admin-backend 中 business/assistant、business/catalog、modules/app/{controller,service,dto,client,security,config}/assistant；必要公共 HTTP 传输及关联日志；对应 test。

**Produces:** 六只读工具、精确内部认证、App AIG01/AIG02/OBS01、完整推荐 DTO；不改变旧接口。

- [x] 阅读 Java 规范、模块文档，核对既有 Catalog/Shop/Cart 和 App 认证/错误类型。
- [x] 先添加有业务价值的核算/边界测试：普通价、预算三口径、门槛 null/0/正数、非默认规格、无匹配、购物袋勾选/库存、本人身份；观察新增测试失败。
- [x] 实现只读候选查询与组合枚举，按设计范围形成推荐事实和金额。
- [x] 实现服务认证工具入口与 App→Python 客户端/DTO、错误映射；注册必要配置，不泄露任何真实配置值。
- [x] OBS01 结构化日志；CA02 可选 X-Assistant-Conversation-Id/X-Assistant-Message-Id/X-Assistant-Action，只影响观测。
- [x] 使用本机 JDK21 跑必要相关测试，确认原认证链和 AI 传输受影响契约。

## Task 2：Python 独立 Agent 与短会话

**Files:** ai-chat/app/{api/v1,schemas,dependencies,services,repositories}/shopping_assistant*、app/shopping_assistant/{agent,tools,schemas,client}.py、prompts/shopping_assistant.py、registry、core/config.py 和对应 tests。

**Consumes:** Task 1 固定的内部六工具契约。

**Produces:** 独立 Agent、JSON API、会话 TTL/归属/串行、中文受控错误、真实调用度量。

- [x] 先添加消息工具循环/只读白名单/TTL与归属/无效输出/超时必要测试，确认失败。
- [x] 独立定义六工具 JSON Schema 和执行映射；调用公共 AnswerGenerator.generate，tool_call_id 对齐结果；禁止原页面包依赖。
- [x] 约束和最近六轮历史、服务身份 runtime、候选 ID 集合、Java 权威结果；模型不自己生成推荐商品事实。
- [x] Redis Repository 保存成功上下文及短处理锁，失败不写成功轮次；清空与过期按设计。
- [x] FastAPI 路由和中文错误、总 deadline、配置；用现有公共基础，不改 RAG/页面业务。
- [x] 运行 Python 相关单元/API测试，提供供真实 HTTP 契约联调复用的依赖注入方式。

## Task 3：App 动态面板与加购

**Files:** app/src/api/assistant.ts、types/api/assistant.ts、stores/assistant-chat.ts、components/AssistantSheet.vue；必要现有 request/shop/cart/悬浮入口；对应 tests/e2e。

**Consumes:** AIG01/AIG02/OBS01 与现有 CA01/CT04/CA02；完整字段以技术设计 5.2 为准。

- [x] 为会话迟到结果、组合预检和原子加购接线添加必要测试，不固定模型回复措辞。
- [x] 请求层仅增加请求级 timeout/timeoutMessage/errorFeedback，默认保留；按设计事件静默、超时文案中文。
- [x] 运行内存 store 管理草稿/消息/发送/组合状态和账号generation；关闭不清空，新对话/换号清理。
- [x] 移除假姓名/假消息/假商品/语音占位；现有组件实现真实文本和推荐卡片、金额、详情/购物袋跳转。
- [x] CA01核对凑单基数、CT04核对推荐，变化整组stale；一次CA02，不乐观加量，以shop受保护快照判成功；加购日志关联头。
- [x] 运行相关测试、typecheck 和 H5 build；必要浏览器联调。

## Task 4：集成核对与交付文档

- [x] 对照三端实际 DTO/工具 JSON，修复直接契约不一致。
- [x] 进行隔离 HTTP 联调：App→Java→Python→Java工具→推荐，模型替身提供tool_calls；不连接业务库。
- [x] 必要时对静态面板执行浏览器消息/卡片/加购用例；注明模型替身和依赖边界。
- [x] 更新需规、技术设计、API/运行文档中的真实完成状态，保留未执行的真机/真实模型/生产部署事项。
- [x] 定向代码审查，仅修复本次直接问题；已通过验证不重复扩大测试。
- [x] 检查diff/编码/换行/秘密和产物，给出实际验证结果。

## 进度与交接记录

初始状态仅有待提交文档；本轮已完成三个工程实现、定向审查及隔离联调。工程文件分别由对应代理负责，根文档与跨工程联调由主代理维护。

## 交付验证记录（2026-12-24）

- Java：JDK21执行相关核算、SQL、工具、App认证/HTTP/OpenAPI、共享AI传输及原AI Controller测试，66项通过；私有工具认证另3项通过。
- Python：38项导购及受影响鉴权、Prompt、模型配置测试通过；get_variants完整描述schema修复后定向测试通过。
- App：定向Node测试18项、19个相关浏览器用例通过；vue-tsc及H5 development build通过。浏览器使用接口替身，包含等待回复时关闭/重开、推荐金额及单次CA02。
- 跨进程：AppShoppingAssistantFlowIT显式执行1项通过，真实HTTP经过Java→Python Agent→Java search/build；校验普通价与总额、CA01/CT04/用户CA02、继续对话、清空及40401。Redis、商品/账号/购物袋事实和模型使用替身；Java测试数据源仅H2。
- 审查发现并修复：Python工具deadline的UTC Z格式、Java默认3000地址、get_variants完整描述限制；排除词上限Java/Python统一100。
- 实施决定：AIG01单独loading=false，面板显示发送中，满足需规“等待时可关闭”；其他请求仍沿用既有默认反馈。
- 文档：App接口增至46；SQL仍26表，无新表/迁移。接口、需规、技术设计与运行配置说明同步。新增文件UTF-8无BOM、LF，原文件保留既有换行。
- 限制：未调用真实模型/真实Redis/业务MySQL，未验证模型效果和性能、Android/iOS真机或生产部署。app.assistant.enabled默认true，可显式设false关闭；未提交或推送。
