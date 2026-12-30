# 寝口袋用户端

使用 Node.js 22.12 或更新版本，在 `app/` 中运行：

```sh
npm ci
npm run dev:h5
```

用户端直接使用 [admin-backend 的49个App接口](../admin-backend/docs/app-api.md)，字段与类型遵循 [新接口设计2.8](../docs/design/app-backend/接口设计.md) 及实际 App Controller/DTO。请求层不转换旧字段或旧响应，旧 `backend/` 工程已删除。

先按后端说明配置并启动 `admin-backend/`，默认端口3000。H5请求同源 `/api/v1/app`，开发代理去掉 `/api` 后转发至 `http://localhost:3000/v1/app`，保留原始Host（含端口）使其与Origin一致。生产站点也须将 `/api/v1/app/**` 转发为后端 `/v1/app/**`，保留Host、Authorization、Content-Type、X-Client-Type、Idempotency-Key等请求头；Nginx可用`proxy_set_header Host $http_host`。若网关必须改写Host，则在后端所选环境YAML的`dorm.app.allowed-origins`填写实际前端来源，避免登录POST被CORS拒绝。

## 组件库与主题

基础 UI 使用 uview-plus 3.4.43 主库，@dcloudio/uni-ui 1.5.12 按需补充；[pages.json](src/pages.json) 的 easycom 同时解析 `up-*`、库内部的 `u-*` 和 `uni-*`。页面通过 `src/components` 的 `UiInput`、`UiTextarea`、`UiSearch`、`UiCheckbox`、`UiSwitch`、`UiProgress` 和已有按钮/搜索/步进/弹层封装引用基础控件，商品卡、地址卡、页面外壳和现有素材继续保留。

[tokens.scss](src/styles/tokens.scss) 是唯一配色来源。[uni.scss](src/uni.scss) 映射两库 Sass 变量，[ui-theme.module.scss](src/styles/ui-theme.module.scss) 导出颜色至 [config/ui.ts](src/config/ui.ts)，由 `setupUi` 配置运行时默认 props。输入的圆角、边框和聚焦效果集中在 [control.scss](src/styles/control.scss)，封装内部转发 H5 输入标签；页面无需使用 `v-input-label` 或重复写聚焦样式。`UiInput` 的 prefix/suffix 插槽放图标、密码显隐和验证码按钮，`UiTextarea` 的 textAlign/fontSize/lineHeight 控制文字；已有皮肤中内嵌输入可用 appearance="plain"。class/style 作用于封装外壳，其余库属性和事件继续透传，页面负责业务校验。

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
- `src/api/` 封装49个接口，包括短信、支付和退款。统一校验数字 `Result(code,data,message,success,traceId,timestamp,details)` 并解包data，不回退旧响应。有效外层timestamp校准 `serverNow()`，供团倒计时使用。
- H5、iOS、Android统一发送 `Authorization: Bearer <sessionToken>`，匿名不发空头，不启用cookie凭证，不获取CSRF。X-Client-Type由请求层确定为h5/ios/android，原生按实际系统信息判端。
- 接口失败由请求层Toast展示message（无图标、3秒、无遮罩）。`ApiError` 保留HTTP状态、数字业务码、traceId、details及Retry-After；网络与格式错误使用本地标识。HTML不显示为业务内容。页面不重复提示同一错误，不显示通用重试按钮。
- 请求默认显示全局加载弹窗，并发全部结束后关闭；`loading:false` 只取消该请求的加载，不改变错误反馈或其他计数。首页读取使用骨架屏，后台支付查询可静默加载。
- `src/stores/session.ts` 经 `src/platform/session-storage.ts` 保存v2快照。H5、iOS、Android统一直接使用uni.getStorageSync/setStorageSync/removeStorageSync，将customer、expiresAt和非空sessionToken保存到普通本地缓存，H5底层为浏览器localStorage。缓存按环境/API地址隔离，旧Cookie形状、无令牌、损坏、过期快照均不能恢复身份。
- 刷新/重启仅恢复本地资料与Bearer，不自动请求/me，也不增加资料探测接口。退出、成功首次设密/改密和当前版本的40101清理会话；40102密码错误及旧请求迟到401不会清掉新会话。改昵称和绑定手机号同步更新快照。收货电话与已验证登录手机号独立。
- 注册须由用户同意协议；验证码登录新号码验证后自动注册。短信账户username可空，通过已绑定手机号的set_password验证码首次设置账号密码；已有密码修改时验证当前密码。首次绑定手机号同时验证密码和bind_phone短信。短信50302如实提示并隐藏当前不可执行入口，不提供固定验证码或虚假发送成功。
- 账号设置按Figma224系列分组列表展示，昵称通过公共BottomSheet编辑；手机号、密码、重置和关于为独立页面。已绑号码换绑使用change_phone验证码，同时验证当前密码或原号码短信；匿名重置使用reset_password验证码且不注册客户。换绑、改密和重置成功清理会话并返回登录。新设置页短信暂不可用时Toast提示，后续可重新请求，不伪造验证码。
- 支付密码、微信绑定、通知和清缓存目前仅静态展示，点击提示筹备中，不清空存储或写入凭据；默认头像不上传，宿舍复用收货地址，关于页读取manifest实际版本及SH01协议/隐私/注销/客服信息。

## 购物袋

[cart.ts](src/api/cart.ts)封装CA01～CA05，响应类型见[购物袋DTO](src/types/api/cart.ts)，页面通过[shop store](src/stores/shop.ts)读取及变更。以下路径均相对 `/v1/app`，需要App Bearer；五个接口均返回完整 `data.items` 快照，字段详见[接口设计](../docs/design/app-backend/接口设计.md#ca01-get-cart)。

| 接口 | 方法与路径 | 用途 |
|---|---|---|
| CA01 | GET /cart | 读取本人购物袋及当前规格状态 |
| CA02 | POST /cart/items | 单项或整组增量加购 |
| CA03 | PUT /cart/items/{variantId} | 设置已有条目的目标数量 |
| CA04 | PUT /cart/selection | 单项或批量设置勾选状态 |
| CA05 | DELETE /cart/items | 通过正文variantIds单项或批量移除 |

购物袋按客户持久化，Pinia仅缓存条目及当前规格信息；加购、改量、勾选和删除成功后回填快照。每规格累计1～99件、每客户最多100种，新增或改量不能超过当前可售量，批量加购全部成功或全部回滚；新条目默认选中，已有项加购保留原勾选。失效行保留供移除，缺失价格不能按0元展示，加购不占库存。

底部导航初次挂载及登录后读取本人快照恢复件数，进入购物袋或基于购物袋创建拼单时刷新。退出/换账号清缓存，不调用删除购物袋；再次登录可恢复，旧账号的迟到响应不覆盖新账号。购物袋下单通过clearCart交由后端扣量，立即购买和拼单不扣普通袋。已有库启用两张购物袋表前按[上线执行命令](../deploy/commands/2026-12-23-01-add-cart.md)更新。

## 下单、支付和页面

商品、购物袋与团详情直接使用variantId、defaultVariant、customerId、groupId等新字段。楼栋/房间由用户填写，不读取配送位置白名单。店铺全天开放；canOrder表示经营配置与当前端支付能力是否齐备。

报价使用 `POST /checkout/quote`；下单提交已确认的groupVersion、逐行数量/单价及四项金额。服务端独立重算，价格变化后由用户重新确认。无地址时展示本地清单与备注，选址后报价；团单使用建团地址快照。

仅订单产生submissionKey，经Idempotency-Key请求头发送。按环境、API地址及客户隔离保存原正文/UUID，超时或断网先查 `GET /orders/submissions/{submissionKey}`。found读取原单；not_found继续保留原键/原正文，由用户继续原提交，不自动换键或替换新报价。成功清理磁盘记录，实例仍保留原正文供订单恢复；购物袋订单正文保留clearCart=true，由后端仅在新单事务扣减本次数量，原单重放不再次扣袋，前端读取购物袋快照；快照刷新失败不改变已建单结果或阻断后续付款；退出保留隔离的未决提交，不跨环境或账号恢复。

服务端明确以40901拒绝旧价格、40903拒绝旧团版本时，页面只读取最新报价供用户再次确认，不自动重新下单；团已有订单时打开原单。支付创建超时或40907表示可能已有未决支付，读取原订单及支付状态；退款40908读取原退款申请，不自动重复申请或收款。

支付/退款不增加客户端请求键，按服务端业务ID和状态恢复。付款共用usePayment：确认页单行默认微信，底部选择微信/支付宝；创建订单后PY01返回渠道授权参数，password分支由PaymentPasswordDialog承接，SDK/redirect分支由平台层拉起。密码第六位自动通过PY03 POST /payments/{paymentId}/confirm提交password；关闭保留待付款单，失败Toast并清空密码。当前后端PlaceholderPaymentGateway只做渠道占位，不调用真实渠道或扣钱；接入真实PaymentGateway后由官方SDK/页面授权，结算流程不用重写。前端不显示模拟付款、开发提示或“确认上次订单”界面；未知提交内部沿用原键核实，已建单后清除待恢复状态。

`EmptyState.vue` 展示空数据，正常空结果和失败后的空数据共用；失败仍由Toast反馈。分页失败保留已有列表。

宿舍拼单详情的“加购我的零食”进入 `pages/group/snacks`。页面复用 GR02、CT01/CT02、CT04 与 GR05，支持分类、商品名/启用规格名搜索和综合/销量/拼单价排序；列表加购默认规格，数量暂存本地且不超过当前库存或99件。点击底部按钮逐项保存变化的绝对数量，0表示移除，再刷新拼单详情；多项保存中途失败会重新读取已成功写入部分。销量按普通单和拼单的累计已付款件数，排除已关闭订单及全额退款，部分退款保留。`tests/group-snack-selection.spec.ts` 验证筛选、保存、移除及库存边界。

公共 `BottomSheet.vue` 通过 `up-overlay` 和 `up-transition` 提供遮罩淡入/淡出、面板从底部滑入/滑出动画，保留进场280ms、退场220ms、header/action 插槽和安全区样式。关闭后保留节点至库的退场回调完成，期间停止交互；进退场生命周期交由组件库管理。系统启用减弱动态效果时取消动画。支付密码框在退场期间保留最后展示的金额和渠道，不改变取消或确认付款逻辑。`tests/bottom-sheet.spec.ts`覆盖进退场、连续开关、减弱动态效果及金额稳定性。

## 页面悬浮助手

所有业务页面（含登录/注册）通过公共 `PageShell.vue` 渲染 `FloatingAssistant.vue`。使用用户提供的透明角色素材，约64px展示；支持触摸/鼠标拖动、松手就近吸边。点击形象或“问问我”打开 `AssistantSheet.vue` 导购弹窗，按 Figma `214:30` 还原；不新增原生插件。

头顶“问问我”提示使用用户提供的透明气泡，分离大气泡与两个圆点，气泡主体约80×60px，文字由代码叠加。进入页面约1.2秒后依次出现圆点、弹出回弹的气泡，停留后上浮淡出，整轮约4秒；角色轻微上跳。两次提示至少间隔60秒，间隔在本次运行中跨页面共享，不写入磁盘。左右停靠时气泡朝页面内侧展开，底图镜像、文字保持正向；拖动、点击或键盘出现时隐藏，顶部不足86px时暂不显示。弹窗打开时隐藏角色与提示，关闭后恢复原位置；减弱动态效果偏好下静态展示并定时消失。

弹窗复用 `BottomSheet.vue`，沿用主题、公共输入框和按钮。公开文字通过 AIG03 SSE 实时追加，done前不允许加购，卡片与金额取最终服务端结果。面板底部随文字和卡片增长滚动；用户上翻暂停，回到底部或自己发送恢复。关闭只隐藏并继续接收，换号/退出取消流并清本地状态。“新对话”切换空白上下文，不调用DELETE，旧聊天可从轻量“历史对话”入口切换或加载更早消息；首次打开可读取最近会话。历史长期保存在Python PostgreSQL，Pinia只缓存当前页和草稿。32秒超时、不自动重试，流关闭全局loading，OBS01静默。加购仍先CA01/CT04预检，再一次CA02更新购物袋快照。

公共 request.ts 复用同一API地址、Bearer、clientType、401清理和错误提示。H5用uni.request分块和连续UTF-8解码；Android/iOS用内置plus.net.XMLHttpRequest读取累计responseText的增量，不新增原生插件。协议见[技术设计](../寝口袋_AI导购助手技术设计文档.md#assistant-history-stream)。原生增量回调、键盘与触摸仍需真机验收。

Pinia的`assistant` store跨页面共享悬浮位置，普通本地缓存只保存版本、左右侧和相对高度，不存身份或聊天。

`tests/floating-assistant.test.mjs`验证边界、吸边、偏好恢复与点击/拖动判定；`tests/floating-assistant.spec.ts`验证各页面展示、跨页/刷新记忆、旧收起缓存兼容、尺寸变化、键盘与支付弹窗，以及气泡消失、提示间隔、左右位置、点击打开弹窗和减弱动态效果。`tests/assistant-sheet.spec.ts`验证动态推荐、单次CA02、关闭重开、访客登录及窄屏交互；`tests/assistant-chat.test.mjs`验证会话与组合状态、预检和账号迟到响应。H5检查不等于iOS/Android真机验证，App仍须分别验收触摸、键盘、安全区、横竖屏及返回导航。

本次H5回归另发现：首页进入商品再返回时，原有`UiIcon`图片挂载可能报`clientWidth`/`appendChild`为空；临时移除悬浮组件后仍能复现，本次未修改首页加载流程。悬浮返回恢复测试使用分类页→商品→返回路径。

## 验证

```sh
npm test
npm run typecheck
npm run build:h5:dev
# 配置设备可达的VITE_APP_API_BASE_URL后：
npm run build:app:dev
```

单元回归覆盖数字包装、三端Bearer、会话v2恢复/清理、旧请求版本隔离、App方法/路径/正文及原提交键恢复。`npm run test:e2e` 使用独立接口夹具验证页面；可执行 `npx playwright install chromium` 安装浏览器，或将PLAYWRIGHT_CHANNEL设为已安装渠道。夹具通过不等于真实供应商或订单全流程通过。购物袋页面回归入口为[cart.spec.ts](tests/cart.spec.ts)，覆盖刷新恢复、数量/勾选/移除，以及购物袋与立即购买的下单来源和服务端扣量。

App已移除自写的原生启动图适配插件，保留 manifest.json 中的启动图配置；Android 使用 uni-app 默认启动图处理，iOS 继续使用 Storyboard。修改原生图标或启动图后需重新打包安装。资源构建不等于iOS/Android真机验证；还需检查会话缓存的杀进程恢复、退出后重启、网络失败。缺少真实短信/支付凭证与设备时，不宣称完整交易或三端真机验收通过。
