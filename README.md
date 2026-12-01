# Sharu AI Studio — Autonomous Bilingual AI Agent (Android)

**Sharu AI Studio** is a Jetpack Compose & Kotlin Android application featuring a black-and-gold Material 3 design, bilingual natural-language support (**English**, **Urdu / اردو**, and **Roman Urdu**), a non-blocking multi-step **Task Execution Engine**, session memory, a modular tool registry, project workspace management, device voice recognition/TTS, and local Room SQLite persistence.

---

## Architecture Overview

- **UI & Theme (`com.example.ui.theme`, `com.example.sharu.ui`)**
  - Obsidian Black (`#0A0A0C`) & Sharu Gold (`#D4AF37`) Material 3 palette with bundled `Space Grotesk`, `Plus Jakarta Sans`, and `JetBrains Mono` typography.
  - Adaptive responsive navigation: bottom `NavigationBar` on phones (`< 600dp`), side `NavigationRail` on medium/tablet displays (`>= 600dp`), and a live telemetry supporting pane on expanded screens (`>= 840dp`).
  - Screens: `DashboardScreen`, `ChatScreen`, `TasksScreen`, `WorkspaceScreen`, `ToolsScreen`, `SettingsScreen`.
- **Task Execution Engine (`com.example.sharu.engine.TaskExecutionEngine`)**
  - Generates unique `SHARU-XXXXXX` task IDs, plans ordered steps, tracks live progress (`0%–100%`), supports **Pause / Resume / Stop**, asks clarifying questions on ambiguous inputs, enforces **Safety & Permission Confirmation** before sensitive operations, retries recoverable tool failures, and records session memory.
- **Modular Tool System (`com.example.sharu.tools`)**
  - **Active Local Tools**: File Reading & Analysis (`file_analysis`), Document & Report Creation (`document_creation`), Data Analysis (`data_analysis`), Project Management (`project_management`), Summarization (`summarization`), Static Code Review (`code_review`).
  - **Sample Mode AI Tools** *(Firebase AI Logic declined — see notice below)*: Code Generation (`code_generation`), Story Generation (`story_generation`), Translation (`translation`), App Development Assistance (`app_dev_assistant`).
  - **Unconfigured External Tools**: Web Research (`web_research`), Image Generation (`image_generation`), Video Generation (`video_generation`) — remain disabled and display `"Tool not configured yet."` until external APIs are configured.
- **Database (`com.example.sharu.data.local.SharuDatabase`)**
  - Room SQLite (`sharu_ai_studio.db`) with 7 tables: `user_accounts`, `agent_tasks`, `chat_messages`, `session_memory`, `workspace_files`, `tool_configs`, and `agent_settings`.
- **Workspace (`com.example.sharu.workspace.WorkspaceManager`)**
  - Creates, reads, edits, uploads (`OpenDocument`), and exports workspace Markdown/code/text files via Android `FileProvider` (`res/xml/file_paths.xml`). Protected files require explicit confirmation before overwrite or deletion.
- **Voice Agent (`com.example.sharu.voice.VoiceAgentManager`)**
  - Integrates Android `SpeechRecognizer` (`en-US` and `ur-PK`), `TextToSpeech`, and Voice Conversation Mode with `RECORD_AUDIO` runtime permission handling and explicit setup diagnostics when device speech services are absent.

---

## Cloud AI & API Keys Notice

- **Gemini AI & Firebase**: Cloud Gemini AI features in Android apps built in AI Studio require **Firebase (`Firebase AI Logic`)**. Because Firebase setup was declined during setup, `SampleAndConfigurableAiRepository` currently returns clearly labeled **Sample Mode** responses with an in-app notice. You can connect live Gemini models later by enabling Firebase and implementing `Firebase.ai` behind the `AiRepository` interface.
- **External Tools & Custom Backend**: Configure API keys strictly on a secure server/backend or AI Studio **Secrets** panel—never hardcode keys in client source code. See `.env.example` for placeholder variable names (`AI_PROVIDER_BASE_URL`, `AI_PROVIDER_API_KEY`, `WEB_RESEARCH_API_KEY`, `IMAGE_GEN_API_KEY`, `VIDEO_GEN_API_KEY`).

---

## Documentation

- **Urdu Setup & User Guide**: See [`docs/URDU_SETUP_AND_USER_GUIDE.md`](docs/URDU_SETUP_AND_USER_GUIDE.md)
- **Build, Database & Export Guide**: See [`docs/BUILD_AND_EXPORT_GUIDE.md`](docs/BUILD_AND_EXPORT_GUIDE.md)

---

## Quick Build Commands

```bash
# Run local JVM unit tests (TaskExecutionEngine, NLU, Serializer, Workspace)
gradle :app:testDebugUnitTest --tests "com.example.SharuAgentEngineUnitTest" --tests "com.example.ExampleUnitTest"

# Build signed Debug APK -> app/build/outputs/apk/debug/app-debug.apk
gradle :app:assembleDebug

# Build signed Release APK (requires KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD env vars)
gradle :app:assembleRelease
```
