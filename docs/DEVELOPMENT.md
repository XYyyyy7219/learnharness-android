# 开发与重建

## 工作区和版本

独立目录为 D:\AI-Workspace\Projects\learnharness-android。origin 指向 XYyyyy7219/learnharness-android 私库，main 为当前集成分支。upstream 指向社区库，保留其 12 个提交，不向上游推送。开发起点为 23b7d4c1910b48002e952a443b43ead29962ed37。后续改动从 main 创建短期分支，按功能或修复提交。查看社区更新时先用 git fetch upstream 和 git diff 比较，不覆盖个人分支。

| 2026-12-13 核对对象 | 提交 | 版本与用途 |
| --- | --- | --- |
| [社区 Android](https://github.com/vyas-devgna/learnharness-android/commit/23b7d4c1910b48002e952a443b43ead29962ed37) | 23b7d4c1 | 0.4.1，Pi 1.4.0，原型基线 |
| [Windows 个人版](https://github.com/XYyyyy7219/learnharness/commit/e850978a439ceeaef6f21771480e8011c812a644) | e850978a | 0.8.2，Pi 1.7.0，仅比对 |
| [原作者主线](https://github.com/amosblomqvist/learnharness/commit/021fa98a355c083c10175641a6dd6523663d8ff1) | 021fa98a | package.json 为 0.8.0，Pi 1.10.0，仅比对 |
| [教学规则](https://github.com/XYyyyy7219/learn-windows/commit/d30fc8b0f6189828716b9e5653e415ed200a3a04) | d30fc8b0 | V2.2 指定基线，仓库最新查询为 a0862347，V0.3 再比较 |

Windows 可用 Node 24.21.0、JDK 21.0.8、Python 3.14.5、Git 2.56.0。PATH 及默认位置未发现完整 Android SDK/NDK、ADB、Rust、独立 Gradle 或 gh。已有 Ubuntu 24.04 注册项，WSL 启动返回 HCS_E_HYPERV_NOT_INSTALLED。没有调整虚拟化或安装完整开发环境。独立缓存位于 android/runtime/cache/local-check，Windows 使用官方 API 36 接口包及临时资源常量做 javac 初筛，实际资源、DEX、签名与 Lint 由 Linux 构建确认。

## 云端构建

登录私库，进入 [Actions](https://github.com/XYyyyy7219/learnharness-android/actions/workflows/ci.yml)，选 MatePad Android 12 Debug → Run workflow → main。仅手动触发，一个 Ubuntu 24.04 标准作业，超时 35 分钟。先核实[免费用量和预算](https://github.com/settings/billing)，不使用付费扩容。计算与产物存储均可能消耗额度，参考 [GitHub 说明](https://docs.github.com/en/billing/concepts/product-billing/github-actions)。不要把模型密钥、签名文件或本地数据加入流水线。

[ci.yml](../.github/workflows/ci.yml) 固定官方 Actions 提交，沿用社区 Android 作业，去掉无关桌面平台矩阵和自动触发。环境使用 Node 26、Java 17、Python 3、Android SDK 36、Build Tools 36.0.0、NDK 29.0.14206865、Rust 1.99.1、Gradle Wrapper 8.14.3、AGP 8.13.2、binutils、bsdtar 与 patchelf。

### Linux 复现

在干净检出、已安装上述依赖的环境执行。ANDROID_HOME 指向 SDK。不要在包含个人资料的工作区打包。

```bash
export NEXT_TELEMETRY_DISABLED=1 ELECTRON_SKIP_BINARY_DOWNLOAD=1
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/29.0.14206865"
python3 -m unittest discover -s android/tests -v
npm ci --no-audit --no-fund
node --import tsx --test tests/android-runtime.test.ts tests/android-demo.test.ts
npm run build
node scripts/build-server.mjs
python3 -u android/prepare.py
android/gradlew -p android testDebugUnitTest assembleDebug lintDebug
apk=android/app/build/outputs/apk/debug/app-debug.apk
python3 android/verify_apk.py --application-id ai.learnharness.android.matepad "$apk"
python3 android/check_native.py "$apk" "$ANDROID_NDK_HOME"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose --print-certs --min-sdk-version 31 "$apk"
"$ANDROID_HOME/build-tools/36.0.0/zipalign" -c -P 16 4 "$apk"
"$ANDROID_HOME/cmdline-tools/latest/bin/apkanalyzer" manifest print "$apk"
sha256sum "$apk"
```

确认实际 Manifest 包名、minSdk 31、targetSdk 36 和 debuggable。Python 脚本负责压缩包与二进制检查，CI 单独用 apkanalyzer 对照实际 Manifest。ZIP 校验、SHA-256、验签与真机验证各自独立。

### 产物与排障

- 成功作业提供 APK、对应提交的 source.zip、SHA256SUMS、commit.txt 及校验报告。报告单独上传 android-reports，含 Gradle、原生准备、Next 构建、JUnit 和 Lint 输出。保留三天，及时保存本地副本。调试签名由临时运行器生成，构建间不能保证证书相同。
- 构建失败先看首个失败步骤和日志。Termux 404 时检查官方索引与锁文件，保留 SHA 校验。NDK 与 Rust 问题先确认实际版本、目标和链接器路径。遇到新 API 报错应修正调用边界，不能用全局忽略 Lint 处理。
- 在 Windows 可单独执行 python -B -m unittest discover -s android/tests -v 以及 node --test tests/android-runtime.test.ts。抽象命名空间套接字测试放在 Linux。更多原始资料见[社区构建](community-android.md)和[桌面开发](community-development.md)。

## 下载后独立检查

先对照 GitHub Artifact 摘要验证外层 ZIP，解压后核对 SHA256SUMS。另用 [Google apksig 8.13.2](https://dl.google.com/dl/android/maven2/com/android/tools/build/apksig/8.13.2/apksig-8.13.2.jar) 在桌面端检查 API 31 验签结果和二进制清单。此库本次使用的 SHA-256 为 c070ed1394629d74641aa0906f60b2ffa1ee77e6366a1f93437f59717b1aeb89。VerifyDownload.java 是 JDK 17+ 工具，不会编进平板应用。

```bash
java --class-path apksig-8.13.2.jar android/VerifyDownload.java "$apk"
python3 android/verify_apk.py --application-id ai.learnharness.android.matepad "$apk"
```

对比签名证书 SHA-256 与云端 signature.txt。测试源码用 python3 -m unittest discover -s android/tests -v，其中 test_api31.py 使用合成的 ZIP 和 ELF，不能代替真实 APK 校验。
