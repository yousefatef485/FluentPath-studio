# AGENTS.md — FluentPath & GeoPath Android Repository Guide

This file provides immediate architectural orientation for AI coding agents (such as OpenCode, Claude Code, Gemini CLI, or Cursor) and human engineers working on **FluentPath**.

## 1. Identity & Build Configuration
- **App Name:** `FluentPath` (`rootProject.name = "FluentPath"`)
- **Application ID:** `com.englishmastery.fluentpath`
- **Android Namespace / Kotlin Root Package:** `com.example` (DO NOT rename `com/example/` directories or `namespace` in `app/build.gradle.kts`)
- **Min / Target / Compile SDK:** `24` / `36` / `36.1`
- **Build Toolchain:** AGP `9.1.1`, Kotlin `2.4.21`, Jetpack Compose BOM `2024.09.00`, KSP `2.3.14`, Room `2.7.0`, Gradle Wrapper `9.3.1`, JDK 17 (source/target Java 11).
- **Signing & Keystores:** Never modify `signingConfigs` in `app/build.gradle.kts` or delete `debug.keystore.base64`. Never commit `debug.keystore`, `*.jks`, `.env`, or `local.properties`.

## 2. Core Architecture (MVVM + Reactive Room + Firebase)
- **Single Activity Entry:** `app/src/main/java/com/example/MainActivity.kt` (`enableEdgeToEdge()`, `AppCompatActivity`, bottom `NavigationBar` / wide-screen `NavigationRail`, `ActiveOverlay` sealed interface for full-screen tools).
- **Central State Holder:** `app/src/main/java/com/example/viewmodel/FluentPathViewModel.kt` exposing `StateFlow<FluentPathUiState>` and `StateFlow<AppSettings>`.
- **Theme, Shapes & Dynamic Icons (`ui/theme/`):**
  - `Theme.kt`: `FluentPathTheme` provides `LocalLayoutDirection` (RTL for Arabic / LTR for English), `LocalFluentTypographyConfig`, and `LocalAppShapeTheme`.
  - `Color.kt` & `Type.kt`: 9 Material 3 color themes (Sky Blue default) + 12 bundled local `.ttf` Arabic/English font families.
  - `AppShapeThemeEngine.kt`: 6 live shape themes, `Modifier.deepLayeredShadow`, `LiveThemeBackground`, `LiveThemeIcon`.
  - `AppIconPickerSheet.kt`: 12 dynamic adaptive launcher icons switched via `PackageManager` (`<activity-alias>` in `AndroidManifest.xml`; `.MainActivityClassic` is `enabled="true"` by default).

## 3. Data & Persistence Layers (`data/` & `workers/`)
- **Room Curriculum DB (`data/room/FluentPathRoomDatabase.kt`, v2 with `MIGRATION_1_2`):**
  - `CurriculumEntities.kt`, `CurriculumDao.kt`, `CurriculumRoomRepository.kt`: vocabulary, grammar lessons, roleplay scenarios, expressions, SM-2 SRS cards, interactive books/chapters, saved AI creations, and online-expanded Geoscience items (`geo_expanded_items`).
- **Room Shadowing DB (`data/room/ShadowingDatabase.kt`, v1):**
  - `ShadowingTrackEntity`, `ShadowingDao`, `ShadowingRepository`, `ShadowingSeedProvider` (60 rich Arabic-translated tracks across `Mystery`, `Daily`, `Geology`, plus `Academic`), and `ShadowingDatabaseExpander` (fetches live excerpts from Wikipedia REST API & Gutendex API, translates to Arabic, persists in Room + Permanent Vault).
- **Permanent Phone Vault (`data/PermanentVaultStorage.kt`):**
  - Zero-permission Scoped Storage (`MediaStore.Files` → `Documents/FluentPath_Vault/`): writes `fluentpath_permanent_vault.json`, `fluentpath_room_backup.db`, and `fluentpath_shadowing_backup.db`. Auto-restores on fresh install after uninstall.
- **Settings (`data/AppSettingsStore.kt`):** Jetpack DataStore Preferences (theme, shape, launcher icon ID, language, fonts, audio speed, bookmarks, study notes, activity heatmap).
- **Cloud & AI (`data/AiTutorRepository.kt`, `data/CameraTranslationManager.kt`, `translation/TranslationEngineManager.kt`, `firebase/`):**
  - Uses **Firebase AI Logic** (`Firebase.ai`, `gemini-3.8-flash`) with App Check (no hardcoded API keys), Firebase Auth (Google Sign-In via Jetpack Credential Manager + Guest Mode), Cloud Firestore (`firestore.rules`), and on-device ML Kit Translation & Text Recognition (`com.google.mlkit:text-recognition`).
- **Background Workers (`workers/`):**
  - `DatabaseAutoExpanderWorker.kt`: `WorkManager` worker (`NetworkType.CONNECTED`) expanding minerals/rocks (Wikipedia PageImages + Macrostrat) and books (Gutendex) into Room.
  - `FluentPathWorkers.kt`: `WorkScheduler` for YouTube playlist sync, study reports, and database auto-expansion.

## 4. Audio & Shadowing (`audio/`)
- `SpeechServices.kt`: `TtsController`, `VoiceRecognizerController`, `PronunciationScorer`.
- `AudioSpeechManager.kt`: `BreakIterator`-powered sentence/word segmentation and continuous narration for the realistic paged book reader (`AudiobookReaderScreen.kt`).
- `DeepShadowingManager.kt`: Live word-highlighted `TextToSpeech` (`onRangeStart` + fallback timer, `0.75x`/`1.0x`/`1.15x`, auto-Loop) + `SpeechRecognizer` word-by-word green/orange grading.
- `CommuteAudioService.kt` & `SoundHapticsManager.kt`: Background media playback and sound/haptic feedback.

## 5. Key UI Screens (`ui/screens/` & `ui/components/`)
- `LearnScreen.kt` (Home dashboard, `DailyStatsBar`, `InteractiveReadableText`, Shadowing Studio / GeoPath / Smart AI Studio launchers, CEFR lessons)
- `ShadowingStudioScreen.kt` (Live word-highlighted Shadowing trainer, tap-word Arabic bubble, Loop/Speed controls, `SpeechRecognizer` scoring, online Wikipedia/Gutendex expander)
- `AudiobookReaderScreen.kt` (3D page-flip `HorizontalPager` book reader, 4 paper themes, bookmarks, Auto Page-Turn TTS)
- `GeoPathScreen.kt`, `AiStudioScreen.kt`, `SmartRequestScreen.kt`, `AiFeatureStudioScreen.kt`, `CameraTranslatorScreen.kt`, `DocumentTranslatorScreen.kt`, `SrsReviewScreen.kt`, `LibraryToolsScreen.kt`, `PracticeScreen.kt`, `ProfileScreen.kt`, `SettingsScreen.kt`
- `ui/components/InteractiveLearningComponents.kt`: `InteractiveReadableText`, `DailyStatsBar`, `AiErrorState`.

## 6. Build & Verification Commands
```bash
# Local / GitHub Actions (with wrapper)
./gradlew :app:assembleDebug --no-daemon

# Run local JVM / Robolectric unit tests
./gradlew :app:testDebugUnitTest --no-daemon
```
