# Android 12 兼容性清单

设备为华为 MatePad 11 DBY-W09，HarmonyOS 4.2.0.213，Android 12 / API 31，Snapdragon 865，arm64-v8a，无 Google Play 服务、无 Root。参数由用户用 AIDA64 确认。运行结果单独记在[交接记录](HANDOVER.md)。

## 源码与构建检查

| 检查点 | V0.1 处理 | 仍须验证 |
| --- | --- | --- |
| 系统版本 | minSdk 33 降至 31，compileSdk、targetSdk 保持 36。仅打包 ARM64。独立包名 ai.learnharness.android.matepad | 华为安装器是否接受 Debug APK |
| 返回键 | API 31、32 使用 onBackPressed，33+ 在独立类内注册 OnBackInvokedDispatcher，二者共用页面处理；避免依赖返回脚本中的 Array.at | 菜单、输入法、历史及退出手势 |
| 输入输出 | 全部宿主源码替换 API 33 的 readNBytes、readAllBytes 和 transferTo。解压按条目复制，缓冲区复用。导出 25 MiB、演示请求 4 MiB、后台状态响应 8 MiB、运行标记 128 字节 | 选择器取消、多选、大文件和空间不足。状态响应超限会推迟停止服务 |
| 前台服务 | Activity 恢复后才请求启动，dataSync 类型，START_NOT_STICKY，非导出。Android 15+ 的 onTimeout 是系统回调，无低版本直接调用。后台空闲检查失败时保留服务 | 鸿蒙清理、长时间后台、系统强杀与重新启动。没有请求忽略电池优化 |
| Node 与动态库 | 设备端 Node.js 26.14.0，Termux 11 包逐项锁哈希。Node 的 Android 版本注记为 API 24。NDK 29 用 API 24 链接器编译 resvg，Canvas 取 npm 锁定的 ARM64 包 | 最终动态加载、系统进程限制、DNS 与证书链。部分 ELF 缺少版本注记，静态符号检查不能证明能启动 |
| WebView | 可见启动页显示实现版本。应用页只访问本地来源，禁用直接文件与内容访问，渲染器退出后重建 | 系统 WebView 版本未知。前端部分页面仍使用 Array.at 等现代接口，需检查样式、空白页和交互 |
| 权限与 GMS | 使用系统文件选择器，不申请全盘访问。Android 宿主未引入 Play 服务 SDK。麦克风只用于录音。API 31 无需运行时通知授权 | 系统文件管理器、通知可见性和无 GMS 下的外部浏览器行为 |
| OAuth | 订阅客户端经一次性本地操作跳转外部 HTTPS。ChatGPT 代码监听 127.0.0.1 随机端口的 /auth/callback，区别于主站固定端口 | V0.2 验证浏览器回跳、取消、超时、授权过程被杀与凭据存储。V0.1 不要求账号 |

## 依赖更新依据

2026-12-13 逐个查询社区旧锁，7 个官方地址返回 HTTP 404。按 [Termux 官方索引](https://packages.termux.dev/apt/termux-main/dists/stable/InRelease) 的 2026-12-12 16:07 UTC 版本更新 Node.js、CA 证书、zlib、resolv-conf、ICU、SQLite 和 libffi。下载的 Packages.gz 与索引中 SHA-256 一致，11 个包与锁文件一致。已用 OpenPGP.js 6.3.3 和 [Termux 官方自动构建公钥](https://github.com/termux/termux-packages/blob/master/packages/termux-keyring/termux-autobuilds.gpg) 验证 InRelease 签名，指纹为 cc72cf8ba7dbfa0182877d045a897d96e57cf20c。Packages.gz 的 SHA-256 为 6750854316adc81ccbe59df197b6ed7bfb87760c427a8e6891392c1640dbcd35。后续若地址轮换，核对官方索引、包依赖、ABI 和哈希后显式更新，禁止忽略哈希差异。

检查脚本读取最终包中的 ELF 架构、加载段对齐、依赖库名和强导入符号，按随包导出与 NDK API 31 系统桩库的并集匹配。不模拟 Android 链接器查找顺序、符号版本、延迟加载或设备策略。

## 查阅依据

- [InputStream 接口版本](https://developer.android.com/reference/java/io/InputStream)与[返回手势迁移](https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture)
- [前台服务版本差异](https://developer.android.com/develop/background-work/services/fgs/changes)和[超时回调](https://developer.android.com/develop/background-work/services/fgs/timeout)
- [系统文档选择器](https://developer.android.com/training/data-storage/shared/documents-files)与[应用验签工具](https://developer.android.com/tools/apksigner)
