# WhatsApp AI Assistant

Native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **WorkManager**, **NotificationListenerService**, **TextToSpeech**, **SpeechRecognizer**, and **Android Keystore**.

## Features Implemented
- **10 Complete Compose Screens + 7-Step Setup Wizard**:
  1. Home Dashboard (`HomeDashboardScreen`) — Real listener connection state, monitoring toggle, live metrics, quick actions, and optional clearly labeled sample data loader.
  2. Group Management (`GroupManagementScreen`) — Auto-discovers `com.whatsapp` and `com.whatsapp.w4b` conversations with per-group reading modes, priority, VIP senders, and custom keyword rules.
  3. Smart Notification Inbox (`NotificationInboxScreen`) — Full-text searchable timeline with priority badges (`P0`–`P5`), reply/open-in-WhatsApp intents, voice replay, and summarize triggers.
  4. Ask Your WhatsApp AI (`AskAiScreen`) — Grounded Q&A with clickable message citations and one-tap task creation.
  5. Tasks & Reminders (`TasksRemindersScreen`) — Action item extraction (explicit user confirmation required before scheduling), `AlarmManager` local reminders, snooze, and zero-permission Android Calendar `ACTION_INSERT` export.
  6. Files & Links Vault (`FilesLinksScreen`) — Notification filename & link indexing plus local document attachment/PDF inspection via Android Storage Access Framework (`OpenDocument` + `PdfRenderer`).
  7. AI Daily Digest (`DailyDigestScreen`) — Deduplicated briefings grouped into decisions, deadlines, and open questions across configurable intervals (`10m`, `15m`, `30m`, `Hourly`, `Daily`).
  8. Voice Assistant (`VoiceAssistantScreen`) — Priority-ordered `TextToSpeech` playback queue, Android `SpeechRecognizer` voice queries, Bluetooth/Wired/Speaker routing awareness, automatic active-call pause, and Hinglish text normalization.
  9. AI Providers (`AiProvidersScreen`) — Local / Offline Intelligence engine status, fallback priority ordering, daily usage cap, and transparent configuration status for Gemini and external proxies.
  10. Settings & Privacy (`SettingsPrivacyScreen`) — Android Keystore AES-256-GCM App Lock PIN, OTP/password/token redaction toggle, retention window, JSON backup/restore via SAF, and full history deletion.

## AI & Cloud Configuration
- **Local / Offline Intelligence**: Works out-of-the-box on device using Room full-history indexing, TF-IDF keyword retrieval, and deterministic rule extraction with prompt-injection neutralization and sensitive-data redaction.
- **Google AI (Gemini via Firebase AI Logic)**: Firebase setup was declined during project initialization, so live cloud Gemini calls are disabled by default. To enable Gemini securely with Firebase App Check (with no embedded API keys), provision Firebase (`firebase-ai` + App Check) and connect `AiRepository` to `Firebase.ai`.
- **Third-Party Providers (Groq / OpenRouter / Hugging Face)**: Client APKs must never embed third-party API keys. Configure a secured backend proxy (such as Cloud Functions) before enabling cloud forwarding.

## Build & Test Commands
- Run unit and Robolectric tests:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- Build debug APK:
  ```bash
  ./gradlew :app:assembleDebug
  ```
- Build release App Bundle (`.aab`) with signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`):
  ```bash
  ./gradlew :app:bundleRelease
  ```

## Manual Device Verification Checklist
1. Install APK on an Android device with WhatsApp (`com.whatsapp`) or WhatsApp Business (`com.whatsapp.w4b`).
2. Open **Setup Wizard** from Home and grant **Notification Access** in Android Settings (`ACTION_NOTIFICATION_LISTENER_SETTINGS`).
3. Verify the Home banner switches to **Notification Listener Connected**.
4. Send a test WhatsApp message containing a PDF filename (`Report.pdf`), a link, and a deadline (`tomorrow at 5 PM`), and verify capture in **Notifications**, **Tasks**, and **Files & Links**.
5. Test Bluetooth/speaker voice playback and active-call pause behavior in **Voice Assistant**.
