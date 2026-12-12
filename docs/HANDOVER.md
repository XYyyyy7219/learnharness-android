# V0.1 项目交接

2026-12-13 启动。请先读 [平板测试步骤](TESTING.md) 与 [兼容性记录](COMPATIBILITY.md)。此处随构建提交附带的是构建前快照，最终校验值与设备状态请以私库 main 最新交接记录为准。

- 原型针对华为 MatePad 11 DBY-W09，Android 12、API 31，arm64-v8a。采用独立包名 ai.learnharness.android.matepad。每次测试先记录 commit.txt 和 APK 的 SHA-256。
- 本地已做 Java 编译初筛、6 个 JUnit、3 个 Python、2 个 Node 测试。Termux 11 包均核对哈希。未使用模拟器，尚无目标平板运行证据。
- 首次构建在 Lint 发现回退方法告警后停止，已做定向处理并申请重新构建。只从验证全部通过的作业提取安装包。
- 下一步先核对构建报告，再请用户反馈安装和启动截图。不要在本轮迁移桌面配置、授权真实账号或更改设备保护。
