# 设备内架构

## 从图标到主界面

1. [MainActivity](../android/app/src/main/java/ai/learnharness/android/MainActivity.java) 恢复到前台后请求启动服务。系统返回键先尝试关闭菜单，再处理网页历史，最后退到后台。
2. [RuntimeService](../android/app/src/main/java/ai/learnharness/android/RuntimeService.java) 建立前台通知，后台线程把 server.zip 解压到应用私有的 runtime 目录。以 SHA-256 标记区分版本，要求 .ready、server.js 和 entry.cjs 均存在。先写临时目录，再改名。更新运行包不删除并列的 profile。
3. 从应用安装目录执行 libnode.so。它是重新命名的 ARM64 Node 可执行文件，依赖由 Android 安装器解出。Java 将数据、临时文件、证书和库的路径传给子进程，V8 老生代上限为 768 MiB，实际总内存待测。
4. [entry.cjs](../android/runtime/entry.cjs) 恢复必要的包链接并加载 Next.js standalone。仅监听 127.0.0.1 的 43871 端口。固定来源可复用 WebView 存储。每次启动产生新随机值，主服务校验 Host、存在时的 Origin 和会话 Cookie。不得把此值写入反馈。
5. 服务最多用 90 秒探测 /api/settings。成功后 WebView 打开本地页面。React 经本地 HTTP 调用 Pi。外部授权在系统浏览器进行。AndroidDemoRunner 使用独立 WebView 和随机命名的本机套接字，不向演示页面提供文件或应用消息通道。

## 生命周期与数据

主界面可见时轮询服务状态。进程中断时显示重试，返回前台时检查服务是否重新启动。界面退到后台后保留十分钟，查询会话、任务与提取状态，空闲才停止，忙碌或状态不明时一分钟后再检查。系统仍可能提前终止服务。Android 15+ 的超时回调会停止服务。未实现永久保活。

学习记录在应用内部 profile/data，登录资料也只应留在应用私有目录。系统备份与设备迁移规则排除该目录。V0.1 不承诺密钥硬件加密，不建议填写真实凭据。文件通过系统选择器授权，导出先存临时文件再复制到选定位置。WebView 不直接开放 file 或 content 访问。服务和网页均独立于 Windows 安装和学习数据。

原始桌面模块边界及教学流程另见[社区架构](community-architecture.md)。后续应先定义数据格式和回归样例，再独立迁移个人版功能。
