# 系统会话存储

本仓库自有模块，无第三方原生安全存储依赖。只提供同步读取、保存、删除字符串，登录快照格式及有效期由 `src/platform/session-storage.ts` 管理。H5 不导入此模块。

- iOS：Security.framework 的 Keychain generic password；服务按 bundle ID 隔离，账号按环境/API 地址隔离。使用 `WhenUnlockedThisDeviceOnly`，不随备份迁移到其他设备。
- Android 6.0+（API 23）：AndroidKeyStore 生成不可导出的 AES 密钥，AES-GCM 每次使用新 IV，并绑定缓存键作为 AAD。SharedPreferences 仅保存 IV 和密文，提交失败返回 false；解密失败删除失效记录。
- 函数保存/删除失败返回 false，由调用层提示；不可用时不回退普通明文存储。清理失败不会恢复内存登录状态，服务端退出/改密仍会撤销会话。

使用支持 UTS 原生混编的 HBuilderX 4.25+，并与项目锁定的 uni-app 编译器版本匹配。CLI 的 `@dcloudio/uni-uts-v1` 已锁定到对应版本。`npm run build:app` 生成 JS 代理和原生源码资源，之后仍需 HBuilderX 云打包或原生构建生成安装包。

真机调试需要包含本模块的自定义基座；修改 `.kt`、`.swift` 或原生配置后重新制作基座/安装包。不能只用普通标准基座或热更新 JS 来验证新原生代码。

发布前分别在 Android/iOS 验证：登录 → 杀进程 → 再开仍登录；退出/改密后重启不恢复；服务端撤销后 401 清理；环境切换不串会话；不可用/损坏存储不恢复无效身份。Node 模拟驱动测试和 App 资源构建不代表系统 Keychain/Keystore 已通过真机验证。

参考：[UTS 插件](https://doc.dcloud.net.cn/uni-app-x/plugin/uts-plugin.html)、[UTS 原生混编](https://doc.dcloud.net.cn/uni-app-x/plugin/uts-plugin-hybrid.html)。
