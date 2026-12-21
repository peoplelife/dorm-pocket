# App 接口实现计划

日期：2026-11-26

依据：`docs/design/app-backend/` 设计2.5、根 `spec.md` 0.38。仅修改模板后端与相关文档，不修改 app/admin/ai-chat 或旧 backend；不连接现有开发/生产库。

- [x] 1. 在同一 Maven 工程增加 dorm 业务域和依赖、独立 App 安全链/异常处理，保留模板 JWT/RBAC 及原响应行为。新路由按设计使用真实 HTTP 状态与统一 Result。
- [x] 2. 为17张表提供手动启用的 Flyway 迁移；默认不自动执行，先检查重名表，不覆盖模板表。测试使用隔离数据库。
- [x] 3. 实现 AC01—AC08 账户/Bearer/短信短期状态；短信未配置返回50302，不发送真实短信。
- [x] 4. 实现 SH01、AD02—AD05、CT01—CT04、GR01—GR07；自由填写地址、首个启用规格、成员权限和团锁。
- [x] 5. 实现 CK01、OR01—OR05；重算报价、成交快照、按规格升序锁库存、仅订单提交键、结果查询和超时关闭。
- [x] 6. 实现 PY01—PY02、RF01—RF02 与配送展示；渠道通过服务端适配接口，未配置明确拒绝，不伪造成功。覆盖收款核验/回放/迟到收款及退款额度规则。
- [x] 7. 核对34路由及OpenAPI字段；运行JDK21全量测试、隔离MySQL交易测试、打包；更新实际实施状态和启动说明。

共享接口约定：`modules.dorm.common.DormException(int code,String message)` / `DormException.of(int)`，`DormIdentity.customerId()` 返回long，`DormIdentity.optionalCustomerId()` 返回Long，`DormWeb.trace(HttpServletRequest)`，`DormIds.parse(String)`；所有Controller显式Result.ok(data, trace)。ID DTO为String，UTC时间Instant；DAO记录可LocalDateTime并显式转UTC。业务代码不直接引用旧backend。

并行边界：账户及安全/公共基础；商品/店铺/地址/拼单；支付/退款/配送；主任务负责迁移、报价/订单/库存、整体集成和验收。上述任务仅通过约定接口协作，独立文件不互相覆盖。测试先验证关键失败，再最小实现；真实渠道只在测试替身中模拟。保留未提交修改，不自动提交或推送。

## 实际验证结果

- JDK21（21.0.11）执行 mvn -ntp test，并在最终修改后执行 mvn -ntp package：292项测试，失败0、错误0、跳过0，BUILD SUCCESS；可执行JAR已打包，构建产物不提交。
- 其中App测试71项；真实MySQL8.4隔离库测试25项，实际Redis脚本测试7项，包含完整HTTP流程、并发下单/入团/验证码、越权、价格变化、支付回放与退款额度。
- 新增协议回归先验证失败再修复：非JSON正文保留415，不能接受JSON时仍返回406 JSON包装；OpenAPI补齐创建/复用201/200及无条件必填字段。
- 迁移在临时MySQL8.4.0实例的随机dorm_test_*库执行；未连接现有业务库。测试完停止33308/33379临时服务；工程迁移开关默认false。
- Java新增文件UTF8无BOM/LF检查及git diff --check通过，文档链接检查通过；既有CRLF文件保持CRLF。前端、旧backend、admin及ai-chat未修改，未提交或推送。
- Flyway11.7.2会提示MySQL8.4高于其声明验证版本；本轮实际17表DDL、外键、CHECK和交易测试已通过。短信/支付真实供应商、验签回调及经营端处理入口仍待接入，不声称已完成真实短信、支付或三端真机验证。
