# LearnHarness for Android · MatePad 11 个人原型

V0.1 用来验证华为 MatePad 11（DBY-W09）能否独立打开 LearnHarness、读写测试文件并保留本机设置。目标为 Android 12 / API 31，限 arm64-v8a。设备上运行本地 Node.js 服务，电脑可以关机。云端模型仍需联网。

**首次试装请先读 [平板测试步骤](docs/TESTING.md)。** 这是临时签名的 Debug 包，请只用空白配置和测试文件。无需登录、安装 Termux 或连接 Google Play 服务。主页提示设置模型属于预期。社区英文界面和 0.4.1 学习引擎仍在使用，个人版教学规则、中文界面及 PDF Reader 尚未迁入。

## 项目入口

| 需要了解 | 文档 |
| --- | --- |
| 对应安装包、实测状态、下一步 | [交接记录](docs/HANDOVER.md) · [变更记录](docs/CHANGELOG.md) |
| 谁负责启动、展示和保存 | [架构](docs/ARCHITECTURE.md) |
| Android 12 兼容性和风险 | [兼容性清单](docs/COMPATIBILITY.md) |
| 如何重建、验签和看日志 | [开发流程](docs/DEVELOPMENT.md) · [手动构建](https://github.com/XYyyyy7219/learnharness-android/actions/workflows/ci.yml) |
| 后续里程碑 | [路线图](docs/ROADMAP.md) |

## 来源与许可

[Amos Blomqvist](https://github.com/amosblomqvist/learnharness) 创建了 LearnHarness，提供原始学习引擎、界面与图标。[Vyas Devgna](https://github.com/vyas-devgna/learnharness-android/tree/23b7d4c1910b48002e952a443b43ead29962ed37) 完成了非官方 Android 移植。本仓库是个人修改版，保留社区 Git 历史、[贡献说明](CREDITS.md)、[社区原说明](docs/community-readme.md) 和 [AGPL-3.0 许可证](LICENSE)。第三方依赖保留各自的许可。随内部构建提供对应提交的源码归档，未发布公开 Release。
