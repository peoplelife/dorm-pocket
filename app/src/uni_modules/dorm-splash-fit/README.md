# Android 启动图等比适配

自有 UTS 原生模块，Android 执行适配；iOS 入口为空操作，使用现有 Storyboard 的 `scaleAspectFill`。H5 不加载此模块。

DCloud 的自定义 PNG 启动图使用 `SplashView` 的 `BitmapDrawable` 背景，默认将宽高分别缩放到屏幕；仅修改 PNG 比例不能覆盖所有手机。本模块通过 `UTSAndroidHookProxy` 在 Application 初始化时注册 Activity 回调，在启动图绘制前将该背景改为等比铺满、居中裁切。原图不增加渐隐、留白或九宫格区域。画面宽高使用同一缩放系数，边界改变时重新计算；启动图关闭时机仍由原配置管理。

模块通过本机 HBuilderX 5.37 提供的 `io.dcloud.WebAppActivity`、`io.dcloud.common.DHInterface.SplashView` 类型定位启动界面，不反射、不修改业务页面或系统启动画面。升级 DCloud 运行库后须核对这两个类型及启动背景实现。监听在完成适配后移除；未匹配到启动界面时最多观察十秒，并仅写入原生日志。

使用支持 UTS 原生混编的 HBuilderX 4.25+。新增 Application Hook 后须重新云打包自定义基座或完整安装包，普通标准基座及仅热更新 JS 不能验证此修复。Android 12+ 的第一段系统启动画面仍由系统管理。

回归源文件为 [CenterCropTest.kt](../../../tests/native/CenterCropTest.kt)，将其与 `utssdk/app-android/CenterCrop.kt` 一起用 Kotlin 编译运行，验证手机、平板及横屏八种尺寸的等比覆盖和中心位置。测试不代表原生应用启动已通过真机验收。

参考：[UTS Application 生命周期](https://doc.dcloud.net.cn/uni-app-x/plugin/uts-plugin.html#应用程序生命周期函数监听)、[UTS 原生混编](https://doc.dcloud.net.cn/uni-app-x/plugin/uts-plugin-hybrid.html)、[DCloud 启动界面](https://uniapp.dcloud.net.cn/tutorial/app-splashscreen.html)。
