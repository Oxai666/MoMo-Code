<h1 align="center">Zai Code</h1>

<p align="center">
  <img src="logo.png" alt="Zai Code Logo" width="140" />
</p>

<p align="center">
  <strong>Android 上的 AI 辅助开发环境</strong>
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="https://github.com/Oxai666/MoMo-Code">GitHub</a>
</p>

Zai Code 是一个自用的 Android 端 AI 开发环境。Agent 可以进入应用内管理的 **PRoot Linux 环境**或已有的 **Termux 环境**：读写项目文件、执行命令、安装工具链、构建与测试、启动本地服务并在手机上调试试应用。

## 这一版的设计取舍

- **没有任何内置系统提示词。** 应用不告诉模型它自己是谁、在哪。工具全关且没选自定义提示词时，请求里只有对话消息本身（纯聊天 / RP 直接可用）。
- **工具默认全部关闭。** 全新安装就是纯对话；到 *设置 → AI Agent 工具* 打开「启用工具」总开关，再逐个开启需要的工具（含 MCP 工具）。没有强制常开的工具。
- **没有默认联网上报/跳转。** 更新清单地址与 GitHub 加速默认留空；没有开发者墙、没有首用同意门、没有彩蛋、没有赞助/合规清单页。
- 自定义系统提示词按预设管理，不写就不注入。

## 主要能力

- **应用内 PRoot Linux**：下载经过校验的 Debian Trixie，或导入兼容的 rootfs（Ubuntu、Alpine 等）；多环境共存，可直接用发行版包管理器和工具链，`proot_command` 与终端共用。
- **Termux 集成**：`run_command` 通过 Termux RunCommandService 执行，返回退出码、stdout、stderr。
- **Agent 工具**（开启后可用）：工作区文件读写/编辑/搜索、全局共享存储文件、命令执行（PRoot / Termux / Shizuku / Root）、联网搜索与网页读取、MCP 客户端、子代理、Skills、记忆、TODO、附件与媒体生成、内置 HTTP/HTTPS 预览服务器、定时任务、设备交互（无障碍 + 可选 Shizuku）、邮件/SSH/WebDAV/FTP、备份与更新工具。
- **Linux GUI 转发**：X11 会话支持 VirGL / Venus / ANGLE 渲染与 VNC 回退，显示在应用内或悬浮窗。
- **编辑与文件**：Sora 编辑器（TextMate 高亮）、双栏文件管理器、本地与 SSH 终端。
- **网页访问**：把聊天界面共享到同网络的电脑浏览器。
- **预览服务器**：内置 HTTP/HTTPS 静态服务器，带请求与 JS 错误日志。

## 构建

需要 JDK 21（17+ 也能编）、Android SDK 37，最低 Android 8.0（minSdk 26）。

```bash
./gradlew assembleRelease      # R8 + 资源裁剪
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```

- `release` 没有正式 keystore 时回退 debug 签名，构建出来的 APK 可直接安装。
- CI（`.github/workflows/build.yml`）每次 push 自动跑单测并出两个包，产物名 `claude-apk-<sha>`。
- 包名：`com.zaicode.app`（debug 包为 `com.zaicode.app.debug`）。

## 仓库结构

| 路径 | 内容 |
| --- | --- |
| `app/` | 主应用模块 |
| `claude_x11/` | X11 / GUI 转发模块与预编译 native 库 |
| `proot_src/` | PRoot 引擎源码（构建期用 SHA-256 校验预编译产物） |
| `third_party/` | JLaTeXMath 与 Unicode 数据 |
| `deepseek_v4_tokenizer/` | 构建期编译进 assets 的 tokenizer |
| `docs/` | 功能与技术文档 |
| `tools/` | APK 体积分析、release 反射校验脚本 |

## 许可与来源

基于 Lyra Code 4.3.2（GNU AGPL-3.0）修改；本仓库的全部修改同样以 AGPL-3.0 发布，见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。
