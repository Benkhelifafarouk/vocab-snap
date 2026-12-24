# VocabSnap

**Translate. Hear it. Own it.**

VocabSnap is an offline-first Android vocabulary trainer built with Kotlin, Jetpack Compose and Material 3. Search a German (or English) word, get its Arabic translation, hear it pronounced instantly, and lock it into long-term memory with a 3-step quiz that keeps bringing back the words you miss.

> **Status:** `v0.1.0-mvp` — first public MVP build.

## Download

Grab the latest APK from the [Releases](../../releases/latest) page:

- `vocab-snap-v0.1.0-mvp-debug.apk` — install directly on your phone (no ADB needed; allow "Install unknown apps" for your browser/file manager).
- `vocab-snap-v0.1.0-mvp-debug.apk.sha256` — verify with `sha256sum -c` or compare against the hash on the release page.

Requirements: Android 8.0 (API 26) or newer, arm64-v8a or armeabi-v7a device.

## Features

### 1. Instant translate + auto-pronunciation
- Home screen with a word/phrase field, source language selector (German `de` default, or English `en`) and Arabic (`ar`) as the target, plus an **OK · Translate** button.
- On OK the Arabic translation is shown right-to-left, the source word is spoken automatically by the device's Text-to-Speech engine, and **Replay** (1.0×) and **Slow 0.7×** buttons are always available.
- Translation pipeline is modular (`TranslationRepository`):
  1. **Bundled offline dictionary** (~250 German and ~170 English common words/phrases) — instant and fully offline.
  2. **ML Kit on-device translation** as a fallback when the offline dictionary has no entry. The language pack is downloaded on first use; a missing connection or pack never crashes the app — it returns a clear, localized message.
- Every successful search is saved automatically to a local Room database (word, Arabic translation, source language, timestamps, search count, mastery level, mistake count).

### 2. Full vocabulary history
- Every searched word listed with its Arabic translation, mastery badge, search count and mistake count.
- Search by word or translation, filter by **All / New / Struggling / Mastered**, and filter by date (**Any date / Today / Last 7 days / Last 30 days**).
- Each row has: play pronunciation, star/favorite, and delete (with confirmation).

### 3. Automatic smart quiz trigger
- Tracks newly added, not-yet-quizzed words. When the backlog reaches the threshold (default **5**, configurable to 5 / 10 / 15 / 20 in Settings) a prompt invites you to quiz; a banner stays visible on Home until you start or the backlog drops.
- No nagging: each batch is prompted once, and dismissing is remembered.
- You can also start a quiz manually from History at any time: **Smart review**, **All history**, **New words only**, or **Wrong words only**.

### 4. 3-step learning flow per word
1. **Learn pronunciation** — word + Arabic translation, auto-played TTS, Replay and Slow 0.7×.
2. **Meaning check** — multiple choice with 4 Arabic options. Distractors are pulled from your own history first, then from the bundled dictionary, then from safe built-in defaults.
3. **Spelling test** — shows the Arabic meaning (and an optional audio hint); you type the exact foreign word. German special keys `ä ö ü ß` are one tap away. Typos are highlighted with a letter-by-letter diff (match / missing / extra / wrong letter) and the correct spelling is revealed.

### 5. Spaced re-queueing
- A wrong answer in step 2 or 3 marks the word **Needs review**, increments its mistake count and re-queues it at the end of the current session.
- Re-queued words are prioritized in future quizzes (most mistakes first) until you get them right in two consecutive quizzes, at which point they become **Mastered**.
- Mastery levels: `New → Learning → Needs review / Almost there → Mastered`.

### 6. Interface & languages
- Dark-first Material 3 design.
- Full **English, German and Arabic** UI with an in-app language picker in the top bar and in Settings. Choosing Arabic switches the whole layout to RTL while foreign words stay LTR and Arabic text stays RTL.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.09.03), Material 3, Navigation Compose |
| Persistence | Room 2.6.1 (vocabulary), DataStore Preferences (settings) |
| Translation | Bundled offline dictionary + ML Kit Translate 17.0.3 (on-device fallback) |
| Audio | Android `TextToSpeech` (de-DE / en-US, 1.0× and 0.7×) |
| Build | AGP 8.5.2, Gradle 8.7, JDK 17, KSP |
| SDK | minSdk 26, targetSdk / compileSdk 34 |

## Project structure

```
app/src/main/java/com/benkhelifafarouk/vocabsnap/
├── VocabSnapApplication.kt      # AppContainer (manual DI)
├── MainActivity.kt
├── domain/                      # Pure Kotlin, JVM-testable
│   ├── MasteryPolicy.kt         # streak, mastery level, mistake handling
│   ├── QuizQueue.kt             # session queue, re-queueing, smart ordering
│   ├── QuizPromptPolicy.kt      # threshold trigger + anti-nag state
│   ├── SpellingChecker.kt       # normalization, German umlauts, diff
│   ├── QuizOptionBuilder.kt     # 4 MCQ options from history first
│   ├── HistoryQuery.kt          # search / mastery / date filtering
│   ├── HistoryStats.kt, Languages.kt, TextNormalizer.kt
├── data/
│   ├── local/                   # Room entity, DAO, database
│   ├── translation/             # TranslationRepository, offline dictionary, ML Kit fallback
│   ├── VocabRepository.kt, VocabularyStore.kt, SettingsRepository.kt
└── ui/
    ├── MainViewModel.kt, QuizViewModel.kt
    ├── VocabSnapApp.kt          # NavHost, bottom bar, localized app wrapper
    ├── screens/                 # Home, History, Quiz, Settings
    ├── components/              # shared composables
    ├── icons/VocabIcons.kt
    ├── tts/TtsController.kt
    └── theme/
```

Unit tests live in `app/src/test/java/com/benkhelifafarouk/vocabsnap/` and cover the domain layer plus the repository's auto-save dedup, history counting, quiz threshold, spelling checks/German normalization, wrong-answer re-queueing and mastery progression (59 tests).

## Build from source

Prerequisites: JDK 17 and the Android SDK with platform 34 and build-tools 34.0.0. Point Gradle at your SDK via `ANDROID_HOME` or a `local.properties` file (`sdk.dir=...`, untracked).

```bash
# Windows
gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug

# macOS / Linux
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

To install on a connected device: `adb install -r app/build/outputs/apk/debug/app-debug.apk`, or copy the APK to your phone and open it.

## Notes & limitations (MVP)

- The APK is signed with the Android debug key — fine for sideloading, not for Play Store distribution.
- The bundled offline dictionary is intentionally small; anything outside it relies on ML Kit's on-device model, which downloads once per language pair and needs a network connection for that first download.
- Only German/English → Arabic is supported in this MVP.

## License

[MIT](LICENSE) © 2026 Benkhelifa Farouk
