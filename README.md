<h1 align="center">Zai Code</h1>

<p align="center">
  <img src="logo.png" alt="Zai Code Logo" width="140" />
</p>

<p align="center">
  <strong>AI-assisted development environment on Android</strong>
</p>

<p align="center">
  <a href="README_zh-CN.md">简体中文</a> ·
  <a href="https://github.com/Oxai666/MoMo-Code">GitHub</a>
</p>

Zai Code is a personal build of an Android AI development environment. The Agent can work inside an app-managed **PRoot Linux environment** or an existing **Termux environment**: read and edit project files, run commands, install toolchains, build and test code, start local servers and debug apps directly on the phone.

## Design choices in this build

- **No built-in system prompt.** The app never tells the model who or where it is. With tools switched off and no custom prompt selected, a request contains only the conversation messages (plain chat / role-play ready).
- **Tools are off by default.** A fresh install is plain chat. Open *Settings → AI Agent tools* and switch on **Enable tools** to give the model any tool; each tool (and MCP tool) can then be enabled individually. Nothing is force-enabled.
- **No default phone-home.** Update manifest URL and GitHub acceleration are unset by default; there is no developer wall, no first-run consent gate, no easter eggs, no sponsor/compliance screens.
- Custom system prompts are supported as named presets; nothing is injected unless you write it.

## Core capabilities

- **App-internal PRoot Linux**: download Debian Trixie or import compatible rootfs archives (Ubuntu, Alpine, …); keep multiple environments; use their package managers and toolchains from the shared terminal or through the Agent's `proot_command`.
- **Termux integration**: `run_command` executes through Termux RunCommandService and returns exit code, stdout and stderr.
- **Agent toolset** (when enabled): workspace file read/write/edit/search, global shared-storage files, command execution (PRoot / Termux / Shizuku / root), web search and page reading, MCP client, sub-agents, Skills, memories, TODO lists, attachments and media generation, mini static HTTP server, scheduled tasks, Android device interaction (accessibility + optional Shizuku), email/SSH/WebDAV/FTP clients, backup and update tools.
- **Linux GUI forwarding**: X11 sessions with VirGL / Venus / ANGLE renderers and VNC fallback, shown inside the app or in a floating overlay.
- **Editor and files**: Sora editor with TextMate highlighting, dual-pane file manager, terminals (local PRoot and SSH).
- **Web access**: serve the chat UI to a desktop browser on the same network.
- **Browser preview server**: built-in HTTP/HTTPS static server with request and JavaScript error logs.

## Build

Requirements: JDK 21 (17+ also compiles), Android SDK 37, Android 8.0+ (minSdk 26).

```bash
./gradlew assembleRelease      # R8 + resource shrinking
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```

- `release` falls back to the debug signing key (no keystore is stored in the repository), so the produced APK installs directly.
- CI (`.github/workflows/build.yml`) runs unit tests and builds both APKs on every push; artifacts are named `claude-apk-<sha>`.
- Application ID: `com.zaicode.app` (debug builds use `com.zaicode.app.debug`).

## Repository layout

| Path | Contents |
| --- | --- |
| `app/` | Android application module |
| `claude_x11/` | X11 / GUI forwarding module and prebuilt native libraries |
| `proot_src/` | PRoot engine sources (prebuilt binaries are verified by SHA-256 at build time) |
| `third_party/` | JLaTeXMath and Unicode data |
| `deepseek_v4_tokenizer/` | Tokenizer JSON compiled into assets at build time |
| `docs/` | Feature and technical documentation |
| `tools/` | APK size analysis, release reflection checks |

## License and origin

Based on Lyra Code 4.3.2 (GNU AGPL-3.0). All modifications in this repository remain under AGPL-3.0; see `LICENSE` and `THIRD_PARTY_NOTICES.md`.
