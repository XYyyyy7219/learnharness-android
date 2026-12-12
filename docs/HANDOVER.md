# V0.1 项目交接 · 2026-12-13

**当前状态为已构建并验签，待 MatePad 11 试装。** 没有 Android 模拟器或目标平板的运行证据。下一步是请用户按 [测试卡](TESTING.md) 反馈安装界面、首页或首个错误截图，暂不接入正式账号和个人教材。

## 唯一对应的试装包

| 项目 | 记录 |
| --- | --- |
| 名称 | LearnHarness-v0.1-MatePad-API31-arm64-debug.apk |
| 版本 / 包名 | 0.1.0-debug.1 / ai.learnharness.android.matepad |
| 构建源码 | [3dbff63732456d74de27c6c4ff05767ab7d95748](https://github.com/XYyyyy7219/learnharness-android/commit/3dbff63732456d74de27c6c4ff05767ab7d95748) |
| 云端 | [第 2 次运行](https://github.com/XYyyyy7219/learnharness-android/actions/runs/49000348330) · [私库产物](https://github.com/XYyyyy7219/learnharness-android/actions/runs/49000348330/artifacts/16628510154)，按 GitHub 记录预计保留至北京时间 2026-12-16 00:58 |
| APK 大小 | 86,400,980 字节，约 82.4 MiB |
| APK SHA-256 | fc7c8abf4ecf575a2c729bff5ed809ae2f74ec279d960cebcb8919b6b4a51d2c |
| 外层 ZIP SHA-256 | d3643d0f246f99313e5a1c39e5f5f4a92186bef17251fab78cad649747bdb51a |
| 签名证书 SHA-256 | 3ec770702928c2f4dde5dd7cef283e19cc2524188a8d6239bcd026c276689803 |
| 支持范围 | minSdk 31，targetSdk 36，compileSdk 36，仅 arm64-v8a，Debug v2 签名 |
| 本地交付目录 | D:\AI-Workspace\Projects\LearnHarness-Android-V0.1 |

以上 SHA-256 区分 APK、下载归档和证书。试装只需要 APK，剩余文件供复核。CI 使用临时调试密钥，没有导出私钥。另一轮云构建的签名很可能不同，不保证能覆盖安装，已有资料需先备份，不要直接卸载。内部试装勿填真实凭据。

## 已验证

- [首次构建](https://github.com/XYyyyy7219/learnharness-android/actions/runs/48999593617) 在 Lint 报 GestureBackNavigation 后停止，未交付。修复见 caef7d3。保留低版本返回入口，对该方法单独标注原因，API 33+ 走系统 Dispatcher。
- 第二次运行完整成功。云端 3 个 Python 测试、3 个 Node 测试、6 个 JUnit 测试全部通过。Lint 零错误，三条提示为目标 API 有更新、Gradle Wrapper 有补丁和不支持 ChromeOS x86_64。为保持现有 targetSdk 36 和 ARM64 设备范围，暂不扩展。
- 11 个 Termux 包与签名索引一致。设备 Node.js 为 26.14.0。13 个原生文件均为 AArch64，加载段按至少 16 KB 对齐，静态导入检查通过。libicudata.so 没有最低 API 注记，其他文件标记 21 或 24。网页运行包已检查入口、哈希、路径与原生文件隔离。
- Windows 初筛用 Java 17 目标编译及 6 个 JVM 测试、2 个 Node 测试。构建后新增的 5 个 Python 负面用例与原有 3 项共 8 项本地通过，见 5253742。该提交只加离线验签工具、测试和说明，未改变 APK 源码。
- 下载后复核外层 SHA-256、内层 SHA256SUMS、源码提交、二进制清单、API 31 验签和证书一致性。保留 source.zip、签名和清单报告、两次运行的构建报告。

## 下一步与定位

1. 请用户在 DBY-W09 / HarmonyOS 4.2.0.213 上先验证系统安装器、三次离线冷启动、字号持久化和文件往返。不要把桌面端或其他机型的验证替代此结果。
2. 若安装器拒绝，记录完整提示，核对 APK 文件哈希与既有同名包，不建议改动系统保护。若停在解压阶段，先核空间和文件状态。若提示 Node 退出，按分类排查可执行文件、系统动态链接、端口或缺失模块。若进入加载页后白屏，先记下系统 WebView 版本和复现步骤。
3. 若后台恢复失败，记录切出时间、是否有前台通知和返回时页面，区分服务被回收与 WebView 被回收。仅收集必要脱敏诊断，不收集完整私有日志。
4. 复现、修复并重新制作单独测试包后再登记设备通过。后续按 [路线图](ROADMAP.md) 验证模型授权及 V2.2。维护流程见[开发说明](DEVELOPMENT.md)。
