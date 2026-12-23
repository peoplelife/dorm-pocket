# 服务端购物袋实施计划

> **For agentic workers:** 使用 `superpowers:subagent-driven-development` 按下列职责并行推进，接口联调和最终验证由主代理串行完成。

**Goal:** 将普通购物袋从 App 内存迁至服务端按客户持久保存，完成查询、加购、改量、选择、删除和原购物袋页面接线。

**Architecture:** App Bearer 确认客户，`modules/app` 接入请求，`business/cart` 管理规则和数据；前端 Pinia 缓存接口快照。`customer_carts` 保存每位客户的购物袋并提供独立写锁，`cart_items` 保存规格、数量和勾选，价格和库存读取现有目录。购物袋订单创建成功时同事务消费本次购买量，重复订单返回不再消费。

**Tech Stack:** Java 21、Spring Boot、MyBatis、MySQL 8.4；uni-app、Vue 3、TypeScript、Pinia。

**Spec:** 用户已确认“先服务端化购物袋再开发 AI”；同步至 [工程规范](../../../spec.md)、[App 接口](../../design/app-backend/接口设计.md)、[数据库设计](../../design/app-backend/数据库设计.md) 和页面交互对照。

## 全局边界

- 当前分支 `master`；AI 需规单独保留在 `feature/ai-development` 的 `6104c65`，不混入本次改动。
- ID 为字符串，金额为整数分，时间为 UTC；App 使用数据库会话 Bearer、普通 Result 和真实 HTTP 错误。
- 每规格累计最多 99 件、每购物袋最多 100 种；新增或改量不超过可售量，不预占库存。
- 新条目默认选中，已有条目加购保留原勾选状态；退出只清前端缓存。
- 只维护现有 schema.sql/seed.sql，不新增迁移或分段 SQL；不连接或升级业务库。
- 保留现有文件编码和换行；不改 UI 主题，不新增错误占位、重试队列或交易幂等键。

## 1. 契约与数据

- [x] 确认前后端共享契约：

```text
GET    /v1/app/cart
POST   /v1/app/cart/items          { items: [{ variantId, quantity }] }
PUT    /v1/app/cart/items/{variantId}  { quantity }
PUT    /v1/app/cart/selection       { variantIds, selected }
DELETE /v1/app/cart/items          { variantIds }

Result.data = { items: [VariantStatus + { quantity, selected }] }
```

- [x] `customer_carts` 使用客户主键、创建时间及客户外键；`cart_items` 增加完整主键、购物袋/规格外键、数量、选中、UTC 时间字段及客户/规格唯一约束；同步部署 schema 副本。
- [x] 更新权威字段表及五个接口请求、响应和错误；既有库不会因应用启动自动升级。

## 2. 后端：cart_backend

**Files:** 新增 `business/cart/{mapper,model,service}`、`modules/app/{controller,dto,service}/cart`；修改扫描配置、App 错误映射、订单 DTO/模型/服务，以及对应请求与 MySQL 测试。

- [x] 先建立必要的请求/业务测试，覆盖本人归属、增量加购、整组失败回滚和数量边界。
- [x] 写操作在事务中按购物袋串行；不排他锁客户记录，避免与原下单的客户外键锁相反；批量查规格，不逐条读取商品。
- [x] 单/整组加购、绝对量修改、选择和删除返回完整快照；失效商品保留条目，敏感目录字段保持可空。
- [x] OR01 新增可选 `clearCart`，默认 false，只允许 individual 购物袋订单为 true；在规格锁之前获取本人购物袋头记录锁，新单内扣本次数量，旧单重放不再扣。
- [x] 必要测试证明并发首次加购不丢增量、批量原子性及订单扣量一次；立即购买与拼单不消费购物袋。

## 3. 前端：cart_frontend

**Files:** 新增 `app/src/api/cart.ts`、`app/src/types/api/cart.ts`；修改 `app/src/stores/shop.ts`、购物袋页及实际受影响调用方、订单类型和必要浏览器用例。

- [x] 页面仍复用现有组件；所有普通袋写入走接口，响应后回填 Pinia。
- [x] 进入购物袋、商品选购及基于袋创建拼单等实际需要处加载快照；未登录不请求受保护购物袋。
- [x] 加购不重复串行查询商品再调写接口；接口本身负责最新价格/库存校验。
- [x] 退出/换账号清缓存；旧账号迟到请求不覆盖新账号状态。
- [x] 购物袋下单携带 `clearCart=true`，立即购买/拼单省略；未知订单恢复保留原字段，成功后只刷新快照，刷新失败不妨碍原成功订单继续付款。
- [x] 浏览器用例验证刷新后恢复、改量/选择/删除及购物袋订单来源；执行类型检查与 H5 构建。

## 4. 文档：cart_docs

- [x] 同步 spec、现行 App 需规、接口、数据库、页面交互、运行与 SQL 说明中的现行决定。
- [x] 新增 2 张业务表及 5 个接口：App 19 表、完整 26 表、App 43 接口；保留历史验收数字。
- [x] 不将 AI 需规带入 master，不扩展后台或模型接入。

## 5. 主代理联调与交付

- [x] 使用 Java 21；仅使用独立临时 MySQL 实例及随机测试库，执行新增购物袋和必要订单测试。
- [x] 检查前后端 DTO、请求方法、字段和购物袋页面实际交互一致；条件允许时使用真实 HTTP 后端完成 H5 联调。
- [x] 只运行与改动有关的验证，检查 diff、编码和链接，通过后停止。
- [x] 报告真实验证结果、未执行的原生真机项目及已有库新增表的启用要求；本轮不主动提交推送或部署。

## 验证记录（2026-12-23）

- 后端使用 Java 21；隔离 MySQL 8.0.28 上购物袋 6 项、原订单 9 项，HTTP 契约 16 项及模块架构 2 项通过，无跳过。目标仍为 MySQL 8.4，本机未验证该版本。
- App 类型检查、H5 生产构建及 7 个相关浏览器用例通过。
- 真实 Spring HTTP 与 H5 联调通过：服务端购物袋恢复、改量刷新持久化、勾选、另一登录浏览器恢复、购物袋结算扣量、订单重放保留新加商品、页面移除。
- 两份 schema 字节一致；改动文件 UTF-8 无 BOM、无混合换行，文档 128 个本地链接有效，diff --check 通过。
- 未连接或升级业务库，未进行 Android/iOS 真机验证，未提交、推送或部署。已有库启用前需补建 customer_carts、cart_items，不能重跑完整建表脚本作为升级。
