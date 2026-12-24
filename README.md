# LexiPulse

**Translate. Hear it. Own it.**

LexiPulse (formerly VocabSnap — the repository keeps the `vocab-snap` slug) is an offline-first Android vocabulary trainer built with Kotlin, Jetpack Compose and Material 3. Search a German (or English) word, get its Arabic translation with grammar and real usage context, hear it pronounced instantly, and lock it into long-term memory with a 3-step quiz that keeps bringing back the words you miss.

> **Status:** `v0.2.0` — LexiPulse rebrand, richer dictionary + context packs, Reverso-style result card and a new adaptive launcher icon.

## Download

Grab the latest APK from the [Releases](../../releases/latest) page:

- `LexiPulse-v0.2.0-debug.apk` — install directly on your phone (no ADB needed; allow "Install unknown apps" for your browser/file manager).
- `LexiPulse-v0.2.0-debug.apk.sha256` — verify with `sha256sum -c` or compare against the hash on the release page.

Requirements: Android 8.0 (API 26) or newer, arm64-v8a or armeabi-v7a device.

### Upgrading from `v0.1.0-mvp`

`v0.2.0` keeps the same `applicationId` (`com.benkhelifafarouk.vocabsnap`) and is signed with the same debug key, so it **updates in place** over `v0.1.0-mvp`: your history, favourites and settings are kept and the app appears as **LexiPulse** on the home screen. Internal class names (`VocabSnapApplication`, `VocabSnapApp`, …) are intentionally unchanged in this release. The old `v0.1.0-mvp` release and its APK stay available on the Releases page.

## What's new in `v0.2.0`

- **LexiPulse brand + adaptive icon** — new label in English, German and Arabic; a dark slate-navy (`#0D1117` → `#132238`) adaptive icon with a speech-bubble/translation mark, teal bidirectional cue (`#2DD4BF`) and sound-wave accent, plus a monochrome themed icon for Android 13+.
- **Reverso-style result card** — primary Arabic translation with part of speech, German noun grammar hints (`der/die/das` + plural, or "no plural"), 1–2 short example sentences with Arabic meaning, nuance note, synonyms and alternative translations as chips, and **Copy / Share / Save** actions.
- **Transparent translation sources** — every result shows a badge telling you exactly where it came from: **Offline dictionary**, **Context pack**, or **ML Kit · on-device**. No silent guessing.
- **Richer local data** — 257 curated German entries and 181 English entries (every German noun with article + plural hint, ~90% with examples), plus two bundled context packs (45 German and 45 English nouns with examples, synonyms and nuance).
- **Quick language swap** — one tap swaps the German/English source direction.
- **Practice from History** — a button right on the result card sends that word straight into a single-word quiz session for review.
- **Cleaner Home input** — compact `From [Deutsch][English] ⇄ [العربية]` bar above the familiar instant input box.

## Features

### 1. Instant translate + auto-pronunciation
- Home screen with a word/phrase field, source language selector (German `de` default, or English `en`) and Arabic (`ar`) as the target, a quick swap button, and an **OK · Translate** button.
- On OK the Arabic translation is shown right-to-left, the source word is spoken automatically by the device's Text-to-Speech engine, and **Replay** (1.0×) and **Slow 0.7×** buttons are always available.
- Translation pipeline is modular (`TranslationRepository`), tried in this order:
  1. **Offline dictionary** (`OfflineDictionary`) — instant and fully offline; structured entries with part of speech, noun grammar, examples, synonyms, alternatives and nuance.
  2. **Context pack** (`ContextProvider` → `TextContextPackProvider`) — a pluggable interface for extra topical context. Bundled packs live in `app/src/main/assets/context_packs/`; a remote provider can implement the same interface without touching the UI. Disabled/offline packs simply fall through.
  3. **ML Kit on-device translation** (`MachineTranslationFallback`) — used when neither local source has the word. The language pack is downloaded on first use; a missing connection or pack never crashes the app — it returns a clear, localized message. ML Kit results are shown honestly without invented grammar/examples.
- Every successful search is saved automatically to a local Room database (word, Arabic translation, source language, timestamps, search count, mastery level, mistake count).

### 2. Reverso-style result card
- Source badge with a short description of what that source guarantees.
- Part-of-speech chip; for German nouns, **Article** and **Plural** pills (or "no plural" for uncountable nouns such as *Wasser*).
- **Context & examples** section (up to 2 short sentences with Arabic meaning).
- **Also means** (alternative Arabic translations, RTL chips) and **Synonyms** chips, plus a nuance note when available.
- **Copy** (with a brief "Copied" confirmation), **Share** (system share sheet) and **Save** (star toggle) actions.
- **Practice from History** button to review the word immediately in the quiz flow.

### 3. Full vocabulary history
- Every searched word listed with its Arabic translation, mastery badge, search count and mistake count.
- Search by word or translation, filter by **All / New / Struggling / Mastered**, and filter by date (**Any date / Today / Last 7 days / Last 30 days**).
- Each row has: play pronunciation, star/favorite, and delete (with confirmation).

### 4. Automatic smart quiz trigger
- Tracks newly added, not-yet-quizzed words. When the backlog reaches the threshold (default **5**, configurable to 5 / 10 / 15 / 20 in Settings) a prompt invites you to quiz; a banner stays visible on Home until you start or the backlog drops.
- No nagging: each batch is prompted once, and dismissing is remembered.
- You can also start a quiz manually from History at any time: **Smart review**, **All history**, **New words only**, or **Wrong words only**.

### 5. 3-step learning flow per word
1. **Learn pronunciation** — word + Arabic translation, auto-played TTS, Replay and Slow 0.7×.
2. **Meaning check** — multiple choice with 4 Arabic options. Distractors are pulled from your own history first, then from the bundled dictionary, then from safe built-in defaults.
3. **Spelling test** — shows the Arabic meaning (and an optional audio hint); you type the exact foreign word. German special keys `ä ö ü ß` are one tap away. Typos are highlighted with a letter-by-letter diff (match / missing / extra / wrong letter) and the correct spelling is revealed.

### 6. Spaced re-queueing
- A wrong answer in step 2 or 3 marks the word **Needs review**, increments its mistake count and re-queues it at the end of the current session.
- Re-queued words are prioritized in future quizzes (most mistakes first) until you get them right in two consecutive quizzes, at which point they become **Mastered**.
- Mastery levels: `New → Learning → Needs review / Almost there → Mastered`.

### 7. Interface & languages
- Dark-first Material 3 design.
- Full **English, German and Arabic** UI with an in-app language picker in the top bar and in Settings. Choosing Arabic switches the whole layout to RTL while foreign words stay LTR and Arabic text stays RTL.
- Settings shows the translation sources card so it is always clear which sources are active and that the optional remote provider is off by default.

## Context pack format

Context packs are plain UTF-8 text files under `app/src/main/assets/context_packs/` (or any remote source implementing `ContextProvider`). They are parsed by `ContextPackParser`:

```text
# comments start with '#' or '//'
pack: de-study
language: de
target: ar

entry: Aufzug
translation: مصعد
pos: noun
article: der
plural: die Aufzüge
example: Der Aufzug ist kaputt. | المصعد معطل.
synonym: Lift; Fahrstuhl
alt: مصعد كهربائي
nuance: Short usage note.
```

- `entry:` / `word:` starts an entry; `translation:` / `arabic:` is required for it to be kept.
- `pos:` accepts `noun`, `verb`, `adjective`, `adverb`, `phrase`, `pronoun`, `preposition`, `conjunction`, `interjection` (anything else becomes `other`). If `article:` or `plural:` is present without `pos:`, the entry is treated as a noun.
- `article: -` and `plural: -` (or `—`) mean "none" — used for uncountable nouns.
- `example:` needs both sides separated by `|`; malformed examples are skipped.
- `synonym:` / `alt:` (also `synonyms:`, `alternative:`, `alternatives:`) accept several values separated by `;`.
- Unknown keys are ignored, so packs stay forward-compatible. Packs without a supported `language:` are rejected.

Bundled packs (`de_study.txt`, `en_study.txt`) are deliberately non-overlapping with the offline lexicon, so they act as a genuine second source.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.09.03), Material 3, Navigation Compose |
| Persistence | Room 2.6.1 (vocabulary), DataStore Preferences (settings) |
| Translation | Bundled offline dictionary + bundled/pluggable context packs + ML Kit Translate 17.0.3 (on-device fallback) |
| Audio | Android `TextToSpeech` (de-DE / en-US, 1.0× and 0.7×) |
| Build | AGP 8.5.2, Gradle 8.7, JDK 17, KSP |
| SDK | minSdk 26, targetSdk / compileSdk 34 |

## Project structure

```
app/src/main/
├── assets/context_packs/        # bundled context pack assets (de_study.txt, en_study.txt)
├── res/drawable/                # adaptive icon layers + monochrome icon
└── java/com/benkhelifafarouk/vocabsnap/
    ├── VocabSnapApplication.kt  # AppContainer (manual DI)
    ├── MainActivity.kt
    ├── domain/                  # Pure Kotlin, JVM-testable
    │   ├── MasteryPolicy.kt     # streak, mastery level, mistake handling
    │   ├── QuizQueue.kt         # session queue, re-queueing, smart ordering, single-word sessions
    │   ├── QuizPromptPolicy.kt  # threshold trigger + anti-nag state
    │   ├── SpellingChecker.kt   # normalization, German umlauts, diff
    │   ├── QuizOptionBuilder.kt # 4 MCQ options from history first
    │   ├── HistoryQuery.kt      # search / mastery / date filtering
    │   ├── HistoryStats.kt, Languages.kt, TextNormalizer.kt
    ├── data/
    │   ├── local/               # Room entity, DAO, database
    │   ├── translation/         # TranslationRepository, DefaultTranslationRepository,
    │   │                        # OfflineDictionary, lexicon/, DictionaryModels,
    │   │                        # ContextPack (parser + provider), ContextPackLoader,
    │   │                        # ML Kit fallback
    │   ├── VocabRepository.kt, VocabularyStore.kt, SettingsRepository.kt
    └── ui/
        ├── MainViewModel.kt, QuizViewModel.kt
        ├── VocabSnapApp.kt      # NavHost, bottom bar, localized app wrapper
        ├── screens/             # Home, TranslationResultCard, History, Quiz, Settings
        ├── components/          # shared composables
        ├── icons/VocabIcons.kt
        ├── tts/TtsController.kt
        └── theme/
```

Unit tests live in `app/src/test/java/com/benkhelifafarouk/vocabsnap/` (90 tests) and cover the domain layer, repository auto-save dedup, history counting, quiz threshold, spelling checks/German normalization, wrong-answer re-queueing, mastery progression, lexicon quality, context pack parsing, translation source selection/fallbacks and English/German/Arabic locale parity.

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

## Notes & limitations

- The APK is signed with the Android debug key — fine for sideloading, not for Play Store distribution.
- The offline dictionary and bundled context packs are curated but finite; anything outside them relies on ML Kit's on-device model, which downloads once per language pair and needs a network connection for that first download.
- The pluggable remote/context provider interface exists and is wired for context packs; no remote service is enabled by default (the Settings screen says so explicitly).
- Only German/English → Arabic is supported.

## License

[MIT](LICENSE) © 2026 Benkhelifa Farouk
