# 结算与付款流程修正执行计划

**目标：** 正常结算只展示商品、地址、报价、支付方式和底部提交按钮；付款统一经过支付渠道接口，当前渠道占位，后续替换真实渠道。用户界面不出现技术恢复按钮或模拟支付文案。

**边界：** 保留现有订单、支付、库存、配送事务和必要的同键去重；不接真实渠道，不操作业务数据库，不提交或推送，不重启用户正在运行的服务。沿用根 spec 的 Java 21、uni-app、整数分、字符串 ID、Bearer、Toast、UTF-8/LF 约定。

- [x] 修复 OrderSubmission.pendingBody：仅未知提交返回待恢复草稿；已创建订单不再进入恢复状态。删除确认页恢复说明及独立按钮，未知结果仍由内部按原键核实，使用标准底部提交操作。
- [x] 用 PaymentPasswordDialog、usePayment 统一确认页与订单详情的付款调用；对外接口改为 payments/{paymentId}/confirm、password，密码输入型渠道参数为 password。UI 使用正常付款文案，取消保留待付款单，失败 Toast 并可继续。
- [x] PaymentGateway 提供渠道能力与确认边界；占位实现隔离在 PlaceholderPaymentGateway，业务服务不再判断具体实现类型。真实渠道不支持应用内密码确认，继续由 SDK/跳转、验签及查单处理。
- [x] 更新对应单测、浏览器用例、后端契约与回归测试；先验证成功提交状态和标准提交界面的失败用例，再实现修复。保留取消、失败、重复确认、越权、超时、库存仅扣一次的验证。
- [x] 同步 spec、接口字段清单、交互对照和运行说明；运行类型检查、H5 构建、前端测试及 JDK21 后端测试，检查编码、文档链接和局部差异。

验收记录（2026-11-30）：

- `npm.cmd run typecheck`、`npm.cmd run build:h5:dev` 通过；`npm.cmd test` 27项通过。
- Edge运行 `npm.cmd run test:e2e -- --workers=1`：66项通过，1项真实后端联调用例因未指定服务而跳过；已检查390px微信、320px支付宝密码面板截图。
- JDK21运行 `mvn.cmd -ntp clean test`：334项，292项通过，42项隔离MySQL/Redis测试未配置而跳过；不代表真实数据库并发已验证。
- 本轮修改文件编码/换行保持不变，未发现新增乱码或尾空格；相关文档本地链接有效，`git -c core.autocrlf=false diff --check` 通过。
- 未接真实支付、未执行iOS/Android真机验证、未重启用户服务。新确认接口需重启admin-backend并刷新前端后联调。
