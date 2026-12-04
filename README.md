# FluentPath & GeoPath (Android · Kotlin · Jetpack Compose)

**FluentPath** (`com.englishmastery.fluentpath`) is an offline-first, AI-enhanced English Mastery & Geoscience Academy Android app built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **ML Kit**, and **Firebase AI Logic**.

## Key Features
- **Shadowing Studio (`ShadowingStudioScreen` + `ShadowingDatabase`):**
  - 60 pre-seeded, Arabic-translated shadowing tracks across **Mystery**, **Daily Life**, and **Geology** (`A2`–`C2`).
  - Live word-by-word highlighting synced with `TextToSpeech` (`0.75x` / `1.0x` / `1.15x` + **Loop** mode).
  - Tap any English word for instant Arabic translation, phonetics, single-word audio, and 1-tap SRS saving.
  - Real-time `SpeechRecognizer` shadowing evaluation with green/orange word accuracy grading and automatic mastery tracking.
  - Online database expansion via **Wikipedia REST API** & **Gutendex API**.
- **Permanent Phone Vault (`Documents/FluentPath_Vault/`):**
  - Scoped-storage (`MediaStore`) backup & automatic fresh-install restoration of Room databases, shadowing mastery, bookmarks, and progress — surviving full app uninstallation with zero broad storage permissions.
- **12 Dynamic Adaptive Launcher Icons & 6-Shape Theme Engine:**
  - Switch between 12 vector adaptive icons (preserving the Classic Original default icon) from Settings, plus 9 color themes, 12 bundled Arabic/English fonts, and automatic RTL/LTR layout direction (`LocalLayoutDirection`).
- **Realistic Paged Audiobook Reader, GeoPath Academy, Camera AR OCR Translator, Document Translator, SM-2 SRS Review & AI Smart Studio.**

## Project Structure
```text
├── .github/workflows/
│   ├── build.yml                     # CI: Builds & uploads Debug APK on every push/PR (JDK 17 + Gradle 9.3.1)
│   └── auto-deliver-apk.yml          # CD: Signs & publishes Release APK to GitHub Releases
├── app/src/main/
│   ├── AndroidManifest.xml           # Permissions + 12 <activity-alias> launcher icons
│   ├── java/com/example/
│   │   ├── MainActivity.kt
│   │   ├── audio/                    # DeepShadowingManager, AudioSpeechManager, SpeechServices, CommuteAudioService
│   │   ├── data/                     # PermanentVaultStorage, CameraTranslationManager, AiTutorRepository, AppSettingsStore
│   │   │   └── room/                 # FluentPathRoomDatabase (v2), ShadowingDatabase (v1)
│   │   ├── firebase/                 # AppCheckConfig, AuthHelper, FirestoreErrorHandler
│   │   ├── translation/              # TranslationEngineManager (Gemini, ML Kit Offline, DeepL, Google Cloud)
│   │   ├── ui/components/            # InteractiveLearningComponents (DailyStatsBar, InteractiveReadableText, AiErrorState)
│   │   ├── ui/screens/               # LearnScreen, ShadowingStudioScreen, AudiobookReaderScreen, SettingsScreen, etc.
│   │   ├── ui/theme/                 # Theme.kt (RTL/LTR), AppShapeThemeEngine.kt, AppIconPickerSheet.kt
│   │   ├── viewmodel/                # FluentPathViewModel.kt
│   │   └── workers/                  # DatabaseAutoExpanderWorker.kt, FluentPathWorkers.kt
│   └── res/                          # Adaptive icons (12), bundled fonts (12), strings (en/ar)
├── AGENTS.md                         # AI coding agent architecture reference
├── gradle/libs.versions.toml         # Centralized Gradle Version Catalog
└── build.gradle.kts / settings.gradle.kts
```

## Building Locally
```bash
chmod +x ./gradlew
./gradlew :app:assembleDebug
```

## Security & Secrets
- Sensitive files (`local.properties`, `.env`, `*.keystore`, `*.jks`, `debug.keystore`) are excluded in `.gitignore`.
- Gemini AI requests use **Firebase AI Logic + App Check** (no hardcoded API keys in source code).
- For GitHub Release signing in `auto-deliver-apk.yml`, configure `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` in GitHub Repository Secrets.
