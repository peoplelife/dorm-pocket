# 寝口袋 App 图标与启动页

图标与启动页采用基于原图编辑的绿色主题版本，保留角色、宿舍场景和 3D 质感，配色与项目的深绿 `#275C40`、青柠绿 `#D9F279` 和暖白 `#F7F8F2` 一致。图标与启动页母图均为无透明通道的 RGB PNG；启动页兜底背景及 Android 导航栏颜色为暖白 `#F7F8F2`。原图备份、模型原始输出及完整提示词保存在 [主题改版素材](../../../../output/imagegen/theme-refresh-2026-11-26/README.md)。

- `app-icon-1024.png`：1024×1024 Android/iOS 共用绿色主题图标母图，无透明通道，不预制圆角。
- `icons/`：Android 和 iPhone/iPad 所需的 17 种图标尺寸，均由同一母图等比缩小，使用无透明通道的 RGB PNG。
- `assistant.png`：用户提供的透明卡通助手缩小为 256×256 RGBA PNG，保留透明背景，用于页面内约 64px 的可拖动悬浮形象，不替换 App 图标或启动图。
- `assistant-thought.png`、`assistant-thought-dot-large.png`、`assistant-thought-dot-small.png`：从用户提供的1024×1024透明想法气泡分离主体和两个圆点，分别缩小为384×286、72×59、56×49的RGBA素材。保留原图配色和透明边缘，代码负责文字、左右朝向及依次出现/淡出动画；不包含烘焙文字，不再次调用生图模型。
- `splash.png`：1170×2532 启动页母图，由 1024×2304 模型输出等比适配，保留品牌名和角色面部。
- `splash/android-*.png`：Android 各密度普通 PNG 启动图，尺寸为 480×1080、720×1620、1080×2430，与模型原图保持相同的 4:9 比例，保留完整画面。由 [Android 等比适配模块](../../uni_modules/dorm-splash-fit/README.md) 在原生绘制时按实际区域等比铺满、居中裁切，不分别拉伸宽高，不添加渐隐、留白或九宫格区域；实际设备显示需真机检查。
- `splash/LaunchScreen.storyboard`：iOS 启动界面源码。启动图使用 scaleAspectFill 等比铺满，按屏幕比例裁切边缘；四边约束相对于整个父视图。宽屏及 iPad 需额外检查品牌名和面部是否被裁切。
- `splash/ios-launch.zip`：原生打包用 Storyboard 包，根目录仅包含一个 `.storyboard` 文件和对应图片。

已在 [manifest.json](../../manifest.json) 的 `app-plus.distribute.icons` 和 `app-plus.distribute.splashscreen` 中配置各平台资源。`app-plus.splashscreen` 设置为首页渲染完成后自动关闭，不额外延时、不显示等待图案。

HBuilderX 应导入包含 `package.json` 的 `app/` 工程目录。上述原生打包资源路径相对于工程根目录，必须使用 `src/static/brand/...`；不要按 `src/manifest.json` 所在目录写成 `static/brand/...`。应用内 `<image>` 的 `/static/...` 路径规则与此不同。

修改图标与原生启动配置后，需要重新原生打包并安装；本次新增 Android 原生适配模块，调试时也须重新制作包含该模块的自定义基座。热更新或普通 H5 预览不会替换系统图标与启动界面。Android 12+ 首段启动画面由系统控制，之后的自定义启动图仍需在实际目标设备验收。iOS Storyboard 已检查 XML、约束与资源引用，但当前 Windows 环境无法运行 Xcode 编译验证。

配置依据：[DCloud App 配置](https://uniapp.dcloud.net.cn/collocation/manifest-app.html)、[DCloud 启动界面说明](https://uniapp.dcloud.net.cn/tutorial/app-splashscreen.html)。
