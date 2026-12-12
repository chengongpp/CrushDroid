# CrushDroid

A **Compose Multiplatform** (Android & Desktop JVM) HTTP/HTTPS client for the **Crush 1.0.0 Server API**.

## Highlights

- **Full Crush 1.0.0 Server API Coverage**: Supports all `/v1` REST endpoints and real-time Server-Sent Events (`/v1/workspaces/{id}/events`) with automatic exponential-backoff reconnection and workspace recovery.
- **HTTP & HTTPS Ready**: Saved multi-server profiles with optional custom reverse-proxy auth headers (`Authorization: Bearer ...`, Basic Auth, etc.) and optional self-signed TLS trust for LAN / Tailscale setups.
- **Unified Collapsible Workspace–Session Tree**: Immediately view all hosted workspaces and their sessions upon connecting; tap any session to attach and jump straight into chat.
- **Portrait Phone & Wide Foldable Adaptive Layout**:
  - Compact phones (`< 600dp`): full-screen Workspace–Session tree + compact `44dp` workspace tab bar with minimal corner radii for maximum screen utilization.
  - Wide foldables / tablets / desktop (`>= 600dp`): permanently docked collapsible Workspace–Session sidebar on the left alongside the active session workspace.
- **Authentic Crush CLI Message Stream & `/` Slash Commands**:
  - Full-width terminal-inspired vertical message blocks (left-railed user prompts, open assistant Markdown flow with GFM tables & line-numbered code blocks, collapsible thinking/reasoning, live `tool_progress` & inline diffs, `!` server shell execution, and interactive modals for Permissions, Agent Questions, GPG Pinentry, and SSH Askpass).
  - Type `/` in the composer to open the live-filtered Crush CLI slash command palette (built-in commands + workspace Skills + MCP Prompts).
- **Complete Extensions & Configuration Suite**:
  - **MCP Servers**: live states, start/refresh/toggle, Docker MCP, Prompts runner, Resource reader, and OAuth launcher.
  - **LSP & Diagnostics**: live states, error/warning/info/hint counts, per-file diagnostics viewer, start/stop controls.
  - **Skills**: browse, toggle, preview `SKILL.md`, and invoke in chat.
  - **Files & Diffs**: session file version history with unified diffs, tracked read files, and host editor context sync.
  - **Models, Providers & Config**: session/large/small model selection, reasoning effort & thinking mode, provider API keys / custom endpoints / OAuth / Copilot import, raw config key editor, and live SSE event log.
- **Typography, Themes & i18n**:
  - Bundled hinted **Sarasa UI SC** & **Sarasa Mono SC** fonts with CJK-aware leading, OpenType kerning (`kern`) & tabular numerals (`tnum`, `zero`), and CJK–Latin optical micro-spacing.
  - **10 built-in themes** (Charmtone Pantera, Gruvbox Dark, Rosé Pine, Rosé Pine Moon, Rosé Pine Dawn Light, Keanu, KITT, Tokyo Night, Catppuccin Mocha, Nord) with server `HostTheme` sync.
  - Full **English** and **简体中文 (Simplified Chinese)** localization.

## Quick Start

### 1. Start Crush 1.0.0 Server
```bash
crush server --host http://0.0.0.0:8080
```
*(For HTTPS and authentication, place Caddy, Nginx, or Tailscale Serve in front of Crush and configure the header in a CrushDroid server profile.)*

### 2. Build Android APK
Requires JDK 17+ and Android SDK (`local.properties` with `sdk.dir=...`):
```bash
./gradlew :composeApp:assembleDebug
# Output: composeApp/build/outputs/apk/debug/composeApp-debug.apk
```

### 3. Run Desktop JVM Client
```bash
./gradlew :composeApp:run
```

### 4. Run Tests
```bash
./gradlew :composeApp:desktopTest
```

## License

- Source code: [MIT License](LICENSE)
- Bundled fonts (Sarasa Gothic) & third-party credits: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)
