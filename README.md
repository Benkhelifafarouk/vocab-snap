# LexiPulse

**Translate. Hear it. Own it.**

LexiPulse (formerly VocabSnap — the repository keeps the `vocab-snap` slug) is an offline-first Android vocabulary trainer built with Kotlin, Jetpack Compose and Material 3. Search a word in German, English, French, Spanish, Italian or Turkish, get its Arabic translation with grammar and real usage context, hear it pronounced instantly, and lock it into long-term memory with a 3-step quiz that keeps bringing back the words you miss.

> **Status:** `v0.3.0` — redesigned adaptive icon, six source languages plus an Arabic ↔ foreign swap mode, and a hardened translation pipeline with verification guardrails.

## Download

Grab the latest APK from the [Releases](../../releases/latest) page:

- `LexiPulse-v0.3.0-debug.apk` — install directly on your phone (no ADB needed; allow "Install unknown apps" for your browser/file manager).
- `LexiPulse-v0.3.0-debug.apk.sha256` — verify with `sha256sum -c` or compare against the hash on the release page.

Requirements: Android 8.0 (API 26) or newer, arm64-v8a or armeabi-v7a device.

### Upgrading from `v0.2.0` / `v0.1.0-mvp`

`v0.3.0` keeps the same `applicationId` (`com.benkhelifafarouk.vocabsnap`) and the same debug signing certificate, so it **updates in place** over `v0.2.0` (and `v0.1.0-mvp`): your history, favourites and settings are kept and the launcher icon/label update to the new LexiPulse mark. Internal class names (`VocabSnapApplication`, `VocabSnapApp`, …) are intentionally unchanged. Older releases and their APKs stay available on the Releases page.

## What's new in `v0.3.0`

- **Redesigned adaptive icon** — an original vector mark combining a dual-pane translation block (blue-gradient back card + white two-pane front card), opposing curved swap arrows (light blue over the top, coral under the bottom) and a central three-bar pulse waveform. Ships as `ic_launcher`, `ic_launcher_round` and a monochrome themed layer (bars cut out with `evenOdd`).
- **More source languages** — the source selector now offers **German, English, French, Spanish, Italian, Turkish and Arabic**. Foreign languages translate into Arabic (default target). Picking Arabic flips the previous source into the target slot, and the swap button toggles **foreign → Arabic ⇄ Arabic → foreign** at any time.
- **Honest fallbacks for new languages** — German and English have bundled offline lexicons (257 + 181 entries) and context packs. French, Spanish, Italian and Turkish use the ML Kit on-device pack; if it isn't downloaded yet or you're offline, the app shows a clear localized message naming the language pair instead of failing silently or crashing.
- **Reverse mode where supported** — Arabic → German/English works offline through the reversed curated lexicons and context packs (examples swapped to match the direction); Arabic → French/Spanish/Italian/Turkish goes through ML Kit. Reverse results are translation-only: they are not added to vocabulary history and the quiz, which stay foreign-word → Arabic.
- **Pipeline guardrails** — every machine/context translation is sanitized (whitespace collapsed, zero-width and bidi control characters stripped, blank output treated as missing) before it can reach the UI or history; every success still carries its exact source badge.
- **Spelling keys per language** — German keeps `ä ö ü ß`; French, Spanish, Italian and Turkish get their own diacritic keys in the spelling step. Turkish dotted/dotless `İ/ı` folding is handled in the spelling checker.
- **UI & TTS for every language** — language dropdown with native names, target pill, per-language Text-to-Speech locales, and a specific notice when no voice is installed for a language.

## Features

### 1. Instant translate + auto-pronunciation
- Home screen with a word/phrase field, a source-language dropdown (Deutsch, English, Français, Español, Italiano, Türkçe, العربية), a swap button, the target language pill and an **OK · Translate** button.
- On OK the translation is shown with the correct text direction, the source word is spoken automatically by the device's Text-To-Speech engine, and **Replay** (1.0×) and **Slow 0.7×** buttons are always available.
- Translation pipeline is modular (`TranslationRepository`), tried in this order:
  1. **Offline dictionary** (`OfflineDictionary`) — instant and fully offline; structured entries with part of speech, noun grammar, examples, synonyms, alternatives and nuance. Used for German/English → Arabic and, reversed, for Arabic → German/English.
  2. **Context pack** (`ContextProvider` → `TextContextPackProvider`) — a pluggable interface for extra topical context, in either direction the pack supports. Bundled packs live in `app/src/main/assets/context_packs/`; a remote provider can implement the same interface without touching the UI. Disabled/offline packs simply fall through.
  3. **ML Kit on-device translation** (`MachineTranslationFallback`) — used for French/Spanish/Italian/Turkish, for Arabic → French/Spanish/Italian/Turkish, and for any word outside the local sources. The language pack is downloaded on first use; a missing connection or pack never crashes the app — it returns a clear, localized message naming the language pair. ML Kit results are shown honestly without invented grammar/examples.
- Every successful foreign → Arabic search is saved automatically to a local Room database (word, Arabic translation, source language, timestamps, search count, mastery level, mistake count).

### 2. Reverso-style result card
- Source badge with a short description of what that source guarantees.
- Part-of-speech chip; for German nouns, **Article** and **Plural** pills (or "no plural" for uncountable nouns such as *Wasser*).
- **Context & examples** section (up to 2 short sentences with meaning).
- **Also means** (alternative translations) and **Synonyms** chips, plus a nuance note when available.
- **Copy** (with a brief "Copied" confirmation), **Share** (system share sheet) and **Save** (star toggle) actions.
- **Practice from History** button to review the word immediately in the quiz flow.
- Reverse (Arabic → foreign) results show a note that they are reference-only and hide Save/Practice.

### 3. Full vocabulary history
- Every searched foreign → Arabic word listed with its Arabic translation, source-language badge (DE/EN/FR/ES/IT/TR), mastery badge, search count and mistake count.
- Search by word or translation, filter by **All / New / Struggling / Mastered**, and filter by date (**Any date / Today / Last 7 days / Last 30 days**).
- Each row has: play pronunciation, star/favorite, and delete (with confirmation).

### 4. Automatic smart quiz trigger
- Tracks newly added, not-yet-quizzed words. When the backlog reaches the threshold (default **5**, configurable to 5 / 10 / 15 / 20 in Settings) a prompt invites you to quiz; a banner stays visible on Home until you start or the backlog drops.
- No nagging: each batch is prompted once, and dismissing is remembered.
- You can also start a quiz manually from History at any time: **Smart review**, **All history**, **New words only**, or **Wrong words only**.

### 5. 3-step learning flow per word
1. **Learn pronunciation** — word + Arabic translation, auto-played TTS, Replay and Slow 0.7×.
2. **Meaning check** — multiple choice with 4 Arabic options. Distractors are pulled from your own history first, then from the bundled dictionary, then from safe built-in defaults.
3. **Spelling test** — shows the Arabic meaning (and an optional audio hint); you type the exact foreign word. Language-specific character keys are one tap away (German `ä ö ü ß`, plus French, Spanish, Italian and Turkish diacritics). Typos are highlighted with a letter-by-letter diff (match / missing / extra / wrong letter) and the correct spelling is revealed.

### 6. Spaced re-queueing
- A wrong answer in step 2 or 3 marks the word **Needs review**, increments its mistake count and re-queues it at the end of the current session.
- Re-queued words are prioritized in future quizzes (most mistakes first) until you get them right in two consecutive quizzes, at which point they become **Mastered**.
- Mastery levels: `New → Learning → Needs review / Almost there → Mastered`.

### 7. Interface & languages
- Dark-first Material 3 design.
- Full **English, German and Arabic** UI with an in-app language picker in the top bar and in Settings. Choosing Arabic switches the whole layout to RTL while foreign words stay LTR and Arabic text stays RTL.
- Settings shows the translation sources card so it is always clear which sources are active and that the optional remote provider is off by default.

## Language support matrix

| Pair | Offline dictionary | Context pack | ML Kit on-device |
| --- | --- | --- | --- |
| German → Arabic | ✅ 257 entries | ✅ 45 nouns | fallback |
| English → Arabic | ✅ 181 entries | ✅ 45 nouns | fallback |
| French / Spanish / Italian / Turkish → Arabic | — | — | ✅ (pack downloads once) |
| Arabic → German / English | ✅ reversed lexicon | ✅ reversed packs | fallback |
| Arabic → French / Spanish / Italian / Turkish | — | — | ✅ (pack downloads once) |

Unsupported pairs (same language, foreign → foreign, unknown codes) are rejected with a localized "not supported" message before any lookup.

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
- Packs are indexed in both directions, so Arabic → German/English can use them offline with examples swapped.

Bundled packs (`de_study.txt`, `en_study.txt`) are deliberately non-overlapping with the offline lexicon, so they act as a genuine second source.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.09.03), Material 3, Navigation Compose |
| Persistence | Room 2.6.1 (vocabulary), DataStore Preferences (settings) |
| Translation | Bundled offline dictionary + bundled/pluggable context packs + ML Kit Translate 17.0.3 (on-device fallback) |
| Audio | Android `TextToSpeech` (de-DE, en-US, fr-FR, es-ES, it-IT, tr-TR, ar; 1.0× and 0.7×) |
| Build | AGP 8.5.2, Gradle 8.7, JDK 17, KSP |
| SDK | minSdk 26, targetSdk / compileSdk 34 |

## Project structure

```
app/src/main/
├── assets/context_packs/        # bundled context pack assets (de_study.txt, en_study.txt)
├── res/drawable/                # adaptive icon layers (background, foreground, monochrome)
└── java/com/benkhelifafarouk/vocabsnap/
    ├── VocabSnapApplication.kt  # AppContainer (manual DI)
    ├── MainActivity.kt
    ├── domain/                  # Pure Kotlin, JVM-testable
    │   ├── Languages.kt         # language codes, pair rules, special characters
    │   ├── MasteryPolicy.kt     # streak, mastery level, mistake handling
    │   ├── QuizQueue.kt         # session queue, re-queueing, smart ordering, single-word sessions
    │   ├── QuizPromptPolicy.kt  # threshold trigger + anti-nag state
    │   ├── SpellingChecker.kt   # normalization, German umlauts, Turkish i, diff
    │   ├── QuizOptionBuilder.kt # 4 MCQ options from history first
    │   ├── HistoryQuery.kt      # search / mastery / date filtering
    │   ├── HistoryStats.kt, TextNormalizer.kt
    ├── data/
    │   ├── local/               # Room entity, DAO, database
    │   ├── translation/         # TranslationRepository, DefaultTranslationRepository,
    │   │                        # TranslationSanitizer, OfflineDictionary, lexicon/,
    │   │                        # DictionaryModels, ContextPack (parser + provider),
    │   │                        # ContextPackLoader, ML Kit fallback
    │   ├── VocabRepository.kt, VocabularyStore.kt, SettingsRepository.kt
    └── ui/
        ├── MainViewModel.kt, QuizViewModel.kt
        ├── VocabSnapApp.kt      # NavHost, bottom bar, localized app wrapper
        ├── screens/             # Home, TranslationResultCard, History, Quiz, Settings
        ├── components/          # shared composables + LanguageLabels
        ├── icons/VocabIcons.kt
        ├── tts/TtsController.kt
        └── theme/
```

Unit tests live in `app/src/test/java/com/benkhelifafarouk/vocabsnap/` (119 tests) and cover the domain layer, repository auto-save dedup, history counting, quiz threshold, spelling checks (German, French, Spanish, Italian, Turkish), wrong-answer re-queueing, mastery progression, lexicon quality, context pack parsing (forward + reverse), translation language-pair routing, source-badge accuracy, output sanitization, graceful offline-model fallback, and English/German/Arabic locale parity + icon checks.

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
- German and English work fully offline (lexicon + context packs). French, Spanish, Italian and Turkish have no bundled lexicon yet and rely on ML Kit's on-device pack, which downloads once per language pair and needs a network connection for that first download.
- Reverse (Arabic → foreign) translations are reference-only and are not added to vocabulary history or quizzes; the quiz model stays foreign word → Arabic meaning.
- The pluggable remote/context provider interface exists and is wired for context packs; no remote service is enabled by default (the Settings screen says so explicitly).

## License

[MIT](LICENSE) © 2026 Benkhelifa Farouk
