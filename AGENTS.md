<!-- BEGIN:nextjs-agent-rules -->

# This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->

# LearnHarness Android 维护约定

- 优先读 [交接](docs/HANDOVER.md)、[兼容性](docs/COMPATIBILITY.md) 和 [测试](docs/TESTING.md)。以实际分支、构建和设备证据为准。
- 此仓库仅维护个人 Android 客户端。origin 是个人私库，upstream 只用于比较社区改动。保留原作者、社区贡献者、许可证和依赖来源。
- 目标是无 GMS 的 DBY-W09，Android API 31，ARM64。新增系统接口需检查最低 API，保留 Android 13+ 行为。禁止通过放宽 WebView 来源校验、关闭安全保护、Root 或要求电脑常开来绕开问题。
- 常规实现和故障修复可自行处理。涉及架构转向、用户数据、收费、公开发布或不可逆操作先确认。不得使用个人凭据、教材、学习记录或真实 Windows 配置做测试。
- 保持手动、限时、免费额度内构建。每次交付测试包要记录提交、构建链接、包名、哈希、验签和已知限制，不上传密钥。没有真机证据时只报告验证到的层级。
- 变更后按 [开发流程](docs/DEVELOPMENT.md) 跑适用的检查，中文更新日志和交接。课程进度与掌握评价分离，V2.2 及插件隔离留在对应里程碑。
