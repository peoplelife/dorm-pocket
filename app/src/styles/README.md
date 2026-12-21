# 寝口袋基础主题

本轮定义配色和少量基础尺寸，尚未建立可运行的 uni-app 工程或实现页面。后续页面与组件从 tokens.scss 取值。

## 设计来源

已通过 Figma MCP 读取以下节点的设计上下文与截图，文件为 xOtx2rF8KYQnA6f1Wul5Wy：

| 节点 | 内容 |
|---|---|
| 1:91 | 商品详情 |
| 1:2 | 首页 |
| 1:676 | 状态栏，非独立页面 |
| 1:147 | 宿舍拼单 |
| 1:214 | 分类 |
| 1:296 | 购物袋 |
| 1:387 | 确认订单 |
| 1:447 | 我的订单 |
| 1:499 | 个人中心 |
| 1:594 | 登录 |
| 1:635 | 注册 |

[查看 Figma](https://www.figma.com/design/xOtx2rF8KYQnA6f1Wul5Wy/Untitled?node-id=1-2&m=dev)

## 配色

| Token | 色值 | 使用位置 |
|---|---|---|
| $color-primary | #275C40 | 主按钮、链接、选中项、品牌区域、成功文字 |
| $color-accent | #D9F279 | 活动底板、邀请按钮、拼单强调；搭配深绿文字 |
| $color-background | #F7F8F2 | 页面暖白底色 |
| $color-surface | #FFFFFF | 商品卡、表单、底部操作区 |
| $color-surface-muted | #F0F2EB | 中性提示、次要背景 |
| $color-input-fill | #ECEFE5 | 首页和分类搜索框 |
| $color-text | #202C24 | 标题、正文、订单关键信息 |
| $color-text-secondary | #606C5B | 小号说明、规格、表单提示 |
| $color-icon-muted | #7B8179 | 次要图标、禁用内容；不用作正常小号文字 |
| $color-border | #E2E7DA | 表单和内容分隔线 |
| $color-price | #D25629 | 大号金额，常规字重至少 24px、粗体至少 19px |
| $color-price-small | #B84520 | 小号价格、优惠明细 |
| $color-success | #275C40 | 成功与正常履约状态 |
| $color-success-surface | #ECF2DC | 免配送进度、正向提示底色 |
| $color-warning | #7A591F | 等待付款、需要注意的状态说明 |
| $color-warning-surface | #F0E5D5 | 警示提示底色 |
| $color-error | #9B391E | 校验失败、取消、危险操作 |

Figma 中反复出现的品牌色、背景色、金额色直接沿用。相近的灰绿背景统一为中性、搜索框和成功提示三类。状态颜色只是视觉语义，不改变后端状态枚举；未付款、退款中、退款完成等必须同时有文字，不能仅靠颜色区分。

`$color-text-secondary`、`$color-price-small` 和 `$color-warning` 是为可读性补充的色值。原稿 #7B8179 小号文字在白底约为 3.99:1，原稿价格色在白底约为 4.11:1。加深后，说明文字在搜索底色上约为 4.76:1，小号金额在白底约为 5.37:1。交互控件还需要明确的标签、焦点和错误反馈。

主按钮使用深绿底白字。青柠绿上使用深绿字，不用白字。页面整体以暖白和白色为主，深绿用于主要动作，青柠绿用于少量强调。首期只定义浅色主题。

## 基础尺寸

- 字体：优先 Noto Sans SC，回退系统中文字体；本轮未引入在线字体或字体文件。
- 正文 14px、辅助文字 12px、标题 22px，基础行高 1.4。页面大标题与金额可按实际设计单独调整。
- 间距使用 8/12/16px，页面水平留白默认 20px。
- 控件圆角 14px，普通卡片圆角 18px；票券、不对称卡片等保留在对应组件中实现。
- 操作控件最小高度 44px。设计里的小号加购图标可保留视觉尺寸，但点击区域需要扩大。
- 不统一用 rpx 缩放所有文字。布局用 flex 和百分比自适应，密度与 safe-area 在真正开发页面时分别验证。

## 接入方式

| 文件 | 职责 |
|---|---|
| tokens.scss | Sass 设计变量，仅定义值，不输出 CSS |
| ../uni.scss | uni-app 标准样式变量映射，仅定义值，不输出 CSS |
| base.scss | page 基础背景、文本与字体，后续从 App.vue 全局引入一次 |

后续组件按需引入变量：

~~~scss
@use "@/styles/tokens" as theme;

.submit-button {
  background-color: theme.$color-primary;
  color: theme.$color-text-on-primary;
  min-height: theme.$control-min-height;
  border-radius: theme.$radius-control;
}
~~~

App.vue 建立后，在其非 scoped 样式中引入一次 base.scss：

~~~scss
@use "./styles/base";
~~~

uni.scss 由 uni-app 构建机制引入，勿在每个组件重复导入 base.scss。后续配置 Sass 的全局注入时，应先验证 uni.scss 与组件 @use 的顺序及作用域。当前只有样式文件，无 App.vue，主题尚未在应用中启用。

## 页面实现时的边界

Figma 是视觉依据，登录和密码规则以需求规格与接口契约为准。原稿中的验证码登录、旧密码长度、积分、优惠券等不因本轮配色而进入 MVP。设计里的状态栏、圆角手机外框与手势条不作为业务页面内容绘制。
