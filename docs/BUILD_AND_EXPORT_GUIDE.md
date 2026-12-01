# Build, Database, API Configuration & Export Guide

## 1. Local Database Schema (`SharuDatabase`)

Room SQLite database file: `sharu_ai_studio.db` (version 1).

| Table | Purpose |
| :--- | :--- |
| `user_accounts` | Local studio profile (`uid`, `displayName`, `email`, `role`, `preferredLanguage`) |
| `agent_tasks` | Full task queue/history (`id`, `instruction`, `planStepsJson`, `progressPercent`, `statusName`, `errorMessage`, `finalResult`, `generatedFilesJson`) |
| `chat_messages` | Bilingual conversation log with Sample Mode flags & attached file names |
| `session_memory` | Active instruction context, completed step summaries, created files, user corrections |
| `workspace_files` | Workspace file metadata (`relativePath`, `mimeType`, `sizeBytes`, `isProtected`) |
| `tool_configs` | Per-tool enable/disable state, safety confirmation requirement, and usage count |
| `agent_settings` | Language preference, Voice Mode/TTS toggles, safety policy, provider config, and usage tracking (`requestsUsed` / `dailyLimit`) |

---

## 2. Features Requiring External APIs or Firebase

| Feature | Current Behavior | How to Activate |
| :--- | :--- | :--- |
| Live Gemini Chat, Code/Story/Translation/App Dev AI | Runs in clearly labeled **Sample Mode** | Enable Firebase (`Firebase AI Logic`) and implement it behind `AiRepository`, or host a verified HTTPS backend proxy. |
| Web Research (`web_research`) | Disabled — `"Tool not configured yet."` | Configure a backend search endpoint backed by `WEB_RESEARCH_API_KEY`. |
| Image Generation (`image_generation`) | Disabled — `"Tool not configured yet."` | Enable Firebase AI Logic (Blaze) Imagen or configure `IMAGE_GEN_API_KEY` on a backend service. |
| Video Generation (`video_generation`) | Disabled — `"Tool not configured yet."` | Configure a backend video endpoint using `VIDEO_GEN_API_KEY`. |
| Urdu Speech-to-Text / TTS | Uses Android `SpeechRecognizer` & `TextToSpeech` | Requires Google Speech Services & Urdu (`ur-PK`) voice data on the target Android device. |

> Never embed private API keys in `app/build.gradle.kts`, `AndroidManifest.xml`, or Kotlin UI files. Use backend environment variables or AI Studio **Secrets**.

---

## 3. Exporting the Complete Project (`Sharu_AI_Studio_Final.zip`)

1. In Google AI Studio, open the **Settings / Export** menu.
2. Click **Export as ZIP** (save the downloaded archive as `Sharu_AI_Studio_Final.zip`) or **Push to GitHub**.
3. Extract the archive locally; it includes `app/`, `gradle/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `.env.example`, `README.md`, and `docs/`.

---

## 4. Building an Installable APK

### Debug APK (For Device Testing)
Open the exported folder in **Android Studio** and run **Build → Build Bundle(s) / APK(s) → Build APK(s)**, or run from terminal:
```bash
gradle :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

Install on a USB-connected phone:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Signed Release APK (For Distribution)
Configure release keystore environment variables expected by `app/build.gradle.kts`:
```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
gradle :app:assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`
