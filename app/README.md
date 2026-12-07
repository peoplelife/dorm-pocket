# 寝口袋用户端

使用 Node.js 22.12 或更新版本，在 `app/` 中运行：

```sh
npm ci
npm run dev:h5
```

用户端直接使用 [admin-backend 的34个App接口](../admin-backend/docs/app-api.md)，字段与类型遵循 [新接口设计2.5](../docs/design/app-backend/接口设计.md) 及实际 App Controller/DTO。请求层不转换旧字段或旧响应，旧 `backend/` 不再是本客户端的接口目标。

先按后端说明配置并启动 `admin-backend/`，默认端口3000。H5请求同源 `/api/v1/app`，开发代理去掉 `/api` 后转发至 `http://localhost:3000/v1/app`，保留原始Host（含端口）使其与Origin一致。生产站点也须将 `/api/v1/app/**` 转发为后端 `/v1/app/**`，保留Host、Authorization、Content-Type、X-Client-Type、Idempotency-Key等请求头；Nginx可用`proxy_set_header Host $http_host`。若网关必须改写Host，则在后端所选环境YAML的`dorm.app.allowed-origins`填写实际前端来源，避免登录POST被CORS拒绝。

## 环境配置

配置按Vite mode加载，经 `src/config/resolve.ts` 校验后注入，从 `src/config/environment.ts` 读取，不按NODE_ENV选择业务环境。

| 环境 | 公开配置 | 本机覆盖，不提交 | H5构建 | App资源构建 |
|---|---|---|---|---|
| 开发 | .env.development | .env.development.local | npm run build:h5:dev | npm run build:app:dev |
| 测试 | .env.test | .env.test.local | npm run build:h5:test | npm run build:app:test |
| 生产 | .env.production | .env.production.local | npm run build:h5:prod | npm run build:app:prod |

`build:h5` / `build:app` 是生产别名；`dev:h5` / `dev:app` 使用开发环境，带 `:test` 的开发命令使用测试环境。H5产物在 `dist/build/h5`，App共用iOS/Android资源在 `dist/build/app`；同一平台各环境产物会覆盖，需及时使用或归档。

复制 [.env.example](.env.example) 为对应本机配置，填写目标环境：

```dotenv
# H5开发代理目标，只填源站，不含/v1/app。
API_PROXY_TARGET=http://localhost:3000
# App直连地址，包含/v1/app；替换为设备实际可达主机。
VITE_APP_API_BASE_URL=https://your-api.example.com/v1/app
```

H5共用 `.env` 中的 `VITE_API_BASE_URL=/api/v1/app`。App必须配置完整HTTP/HTTPS地址；测试/生产公开文件不预填实际服务器，缺少App地址或H5开发代理目标时会明确报错。手机的localhost指手机自身。公开构建配置不存密码、令牌或渠道密钥。

Vite优先级为进程环境变量 > `.env.<mode>.local` > `.env.<mode>` > `.env.local` > `.env`。不建议把环境专属地址写入共用 `.env.local`；检查已有本地覆盖，避免旧端口/前缀继续覆盖公开配置。改配置后须重启开发服务或重新构建。

HBuilderX导入含package.json的 `app/`。先运行对应CLI命令生成目标环境资源，再走资源/原生打包流程；HBuilderX重新编译源码会重新选择mode，不假设它继承之前CLI的环境。接口地址由环境配置管理，`src/manifest.json` 继续负责应用身份、版本、权限、图标和启动页。图标/启动页路径相对 `app/`，使用 `src/static/brand/...`。

## 请求和认证

- `src/types/api/` 定义全部新DTO及逐字段中文说明；ID与团版本使用字符串、金额整数分、时间UTC。
- `src/api/` 封装34个接口，包括短信、支付和退款。统一校验数字 `Result(code,data,message,success,traceId,timestamp,details)` 并解包data，不回退旧响应。有效外层timestamp校准 `serverNow()`，供团倒计时使用。
- H5、iOS、Android统一发送 `Authorization: Bearer <sessionToken>`，匿名不发空头，不启用cookie凭证，不获取CSRF。X-Client-Type由请求层确定为h5/ios/android，原生按实际系统信息判端。
- 接口失败由请求层Toast展示message（无图标、3秒、无遮罩）。`ApiError` 保留HTTP状态、数字业务码、traceId、details及Retry-After；网络与格式错误使用本地标识。HTML不显示为业务内容。页面不重复提示同一错误，不显示通用重试按钮。
- 请求默认显示全局加载弹窗，并发全部结束后关闭；`loading:false` 只取消该请求的加载，不改变错误反馈或其他计数。首页读取使用骨架屏，后台支付查询可静默加载。
- `src/stores/session.ts` 经 `src/platform/session-storage.ts` 保存v2快照。H5本地持久化customer、expiresAt和非空sessionToken；原生整份快照只写 [系统安全存储模块](src/uni_modules/dorm-secure-session/README.md)，不降级普通缓存。缓存按环境/API地址隔离，旧Cookie形状、无令牌、损坏、过期快照均不能恢复身份。
- 刷新/重启仅恢复本地资料与Bearer，不自动请求/me，也不增加资料探测接口。退出、成功首次设密/改密和当前版本的40101清理会话；40102密码错误及旧请求迟到401不会清掉新会话。改昵称和绑定手机号同步更新快照。收货电话与已验证登录手机号独立。
- 注册须由用户同意协议；验证码登录新号码验证后自动注册。短信账户username可空，通过已绑定手机号的set_password验证码首次设置账号密码；已有密码修改时验证当前密码。首次绑定手机号同时验证密码和bind_phone短信。短信50302如实提示并隐藏当前不可执行入口，不提供固定验证码或虚假发送成功。

## 下单、支付和页面

商品、购物袋与团详情直接使用variantId、defaultVariant、customerId、groupId等新字段。楼栋/房间由用户填写，不读取配送位置白名单。店铺全天开放；canOrder表示经营配置与当前端支付能力是否齐备。

报价使用 `POST /checkout/quote`；下单提交已确认的groupVersion、逐行数量/单价及四项金额。服务端独立重算，价格变化后由用户重新确认。无地址时展示本地清单与备注，选址后报价；团单使用建团地址快照。

仅订单产生submissionKey，经Idempotency-Key请求头发送。按环境、API地址及客户隔离保存原正文/UUID，超时或断网先查 `GET /orders/submissions/{submissionKey}`。found读取原单；not_found继续保留原键/原正文，由用户继续原提交，不自动换键或替换新报价。成功清理磁盘记录，实例仍保留原正文供清理购物袋；退出保留隔离的未决提交，不跨环境或账号恢复。

服务端明确以40901拒绝旧价格、40903拒绝旧团版本时，页面只读取最新报价供用户再次确认，不自动重新下单；团已有订单时打开原单。支付创建超时或40907表示可能已有未决支付，读取原订单及支付状态；退款40908读取原退款申请，不自动重复申请或收款。

支付/退款不增加客户端请求键，按服务端业务ID和状态恢复。付款共用usePayment：确认页单行默认微信，底部选择微信/支付宝；创建订单后PY01返回渠道授权参数，password分支由PaymentPasswordDialog承接，SDK/redirect分支由平台层拉起。密码第六位自动通过PY03 POST /payments/{paymentId}/confirm提交password；关闭保留待付款单，失败Toast并清空密码。当前后端PlaceholderPaymentGateway只做渠道占位，不调用真实渠道或扣钱；接入真实PaymentGateway后由官方SDK/页面授权，结算流程不用重写。前端不显示模拟付款、开发提示或“确认上次订单”界面；未知提交内部沿用原键核实，已建单后清除待恢复状态。

`EmptyState.vue` 展示空数据，正常空结果和失败后的空数据共用；失败仍由Toast反馈。分页失败保留已有列表。

## 验证

```sh
npm test
npm run typecheck
npm run build:h5:dev
# 配置设备可达的VITE_APP_API_BASE_URL后：
npm run build:app:dev
```

单元回归覆盖数字包装、三端Bearer、会话v2恢复/清理、旧请求版本隔离、34条方法/路径/正文及原提交键恢复。`npm run test:e2e` 使用独立接口夹具验证页面；可执行 `npx playwright install chromium` 安装浏览器，或将PLAYWRIGHT_CHANNEL设为已安装渠道。夹具通过不等于真实供应商或订单全流程通过。

App安全存储含UTS与原生混编，需兼容的HBuilderX和自定义调试基座/原生包。资源构建不等于iOS/Android真机验证；还需检查杀进程恢复、退出后重启、密钥失效、网络失败。缺少真实短信/支付凭证与设备时，不宣称完整交易或三端真机验收通过。
