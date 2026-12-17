<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon-Dark.png">
  <source media="(prefers-color-scheme: light)" srcset="iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon.png">
  <img alt="Daylo App Icon" src="iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon.png" width="120">
</picture>

# Daylo

**Your private, offline-first personal assistant for daily life.**  
*Prayer Times · Medicine · Water · Workouts · Expenses · Bills · Savings · Reading · Notes & Links*

Built for **Android & iOS** from one **Kotlin Multiplatform** & **Compose Multiplatform** codebase — in **English** and **Arabic (RTL)**.

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.5-6E86FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.5" />
  <img src="https://img.shields.io/badge/Compose_Multiplatform-1.13-3CC8FF?style=for-the-badge&logo=jetpackcompose&logoColor=111111" alt="Compose Multiplatform 1.13" />
  <img src="https://img.shields.io/badge/Android_%26_iOS-Shared_UI-2ED47A?style=for-the-badge" alt="Android and iOS" />
  <img src="https://img.shields.io/badge/Clean_Architecture-Konsist_Enforced-FF6B6B?style=for-the-badge" alt="Clean Architecture" />
  <img src="https://img.shields.io/badge/Offline--First-100%25_Local-FF8A1F?style=for-the-badge" alt="Offline-First" />
  <img src="https://img.shields.io/badge/English_%26_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9-RTL-B98CFF?style=for-the-badge" alt="English and Arabic RTL" />
  <img src="https://img.shields.io/badge/Gemini_AI-Free_BYOK-3CC8FF?style=for-the-badge&logo=googlegemini&logoColor=111111" alt="Gemini AI BYOK" />
</p>

<p>
  <a href="#why-daylo">Why Daylo</a> ·
  <a href="#features">Features</a> ·
  <a href="#ai-assistant-optional--free-tier">AI Assistant</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#tech-stack">Tech Stack</a> ·
  <a href="#getting-started">Getting Started</a> ·
  <a href="#documentation">Documentation</a>
</p>

</div>

---

## Why Daylo

| Principle | How Daylo delivers it |
|---|---|
| **Offline-First & Private** | All personal records live strictly on your device in Room SQLite. Zero accounts, zero analytics, zero servers — and zero network calls when AI is off. |
| **Bilingual English & Arabic (RTL)** | First-class RTL layout mirroring, Arabic-Indic numerals, 6-form Arabic pluralization, and Arabic-aware SQLite FTS4 search (prefix-article insensitive). |
| **Bespoke Design System (No Material)** | Built purely on Compose `foundation` + `ui` with the Readex Pro typeface, floating glass tab bar, dark/light themes, and section-coded color tokens. |
| **Optional BYOK Gemini Assistant** | Bring your own free Google AI Studio key (`store = false`), encrypted in Android Keystore / Apple Keychain, with Preview & Confirm cards before any write and per-area privacy toggles. |

---

## Features

- **Today & Android Widget:** Unified daily dashboard aggregating next prayer, today’s doses, hydration progress, bills due (overdue first), month spend, and current reading — plus a resizable **Glance** home-screen widget that masks details when App Lock is enabled.
- **Prayer Times & Silent-Bypass Takbeer Alarms (`Prayer` tab):** Offline 5-prayer + Sunrise calculation (Egyptian Survey default & major Arab/global methods, governorate/city presets, day stepper), prayed tracking, and exact-time loud Arabic Takbeer alarms (`AudioAttributes.USAGE_ALARM` foreground service on Android so it rings aloud even when the phone is on Silent/Vibrate; Time-Sensitive custom-sound notifications on iOS).
- **Health (`Medicine` · `Water` · `Workout`):**
  - **Medicine:** Flexible schedules, refill/stock tracking, loud reminder notifications (Taken / Snooze 10m / Skip), and opt-in **Strong Alerts** (full-screen lockscreen alarm on Android, Time-Sensitive alert on iOS, plus an offline due-dose banner).
  - **Water:** One-tap glass/bottle logging (default 2.5 L goal) with customizable interval reminders.
  - **Workout:** Two-tap repeated set logging, built-in rest timer with vibration, weight stored in grams for exact precision, and 8-week progress charts.
- **Money (`Expenses` · `Bills` · `Savings`):**
  - **Expenses:** Exact EGP accounting (`Money` in piasters, never floating point), custom color-coded categories, daily bar & category charts, compressed receipt photos, and optional **Scan with AI**.
  - **Bills & Subscriptions:** Weekly, monthly, yearly, or N-day cycles with transactional **Mark paid -> Expense** updates.
  - **Savings Goals:** Target tracking, move history, and automatic monthly pacing when a target date is set.
- **Library (`Reading` · `Notes & Links`):**
  - **Reading:** Book shelves (*Want to read*, *Reading*, *Finished*), quick `+10 pages` actions, and 1–5 star ratings.
  - **Notes & Links:** `#tag` parsing, pinned items, Android **Share to Daylo** text/URL capture, Arabic-aware FTS4 search, and optional AI title/summary/tag suggestions.
- **Privacy & Security:** Biometric / device-credential **App Lock**, plus **AES-256-GCM + PBKDF2** encrypted portable backup files (excluding `device_*` settings and local receipt photos).

> Explore the clickable interactive prototype in [`daylo-plan.html`](daylo-plan.html).

---

## AI Assistant (Optional · Free Tier)

Daylo includes a zero-library `:core:ai` client built directly over the **Gemini Interactions API v1** (`HttpURLConnection` on Android/JVM, `NSURLSession` on iOS):

- **Fast & Resilient by Default:** Defaults to **`gemini-3.5-flash-lite`** for sub-second responses on Google’s free tier, with optional **`gemini-4-hydrogen`** and automatic fallback to Flash-Lite if Hydrogen hits timeouts or `5xx` demand spikes.
- **Strict Zero-Surprise Privacy:** Always sets `store = false`; your key is stored encrypted in Android Keystore / Apple Keychain and excluded from backups.
- **Safe Quick Capture Across All 4 Tabs:** Tap the Sparkle button on *Today*, *Health*, *Money*, or *Library* to draft actions via text or photos — nothing is saved until you tap **Confirm** on the Preview card.
- **Scoped Read-Only Tool Calling:** Multi-hop local tool execution (`LocalToolExecutor`, capped at 4 hops) answers questions about your spending, medicine adherence, water, bills, savings pace, workouts, and notes strictly within the 8 `AiScope` areas you enable.

---

## Architecture

Daylo enforces strict **Clean Architecture** boundaries (`:domain` / `:data` / `:presentation` + thin `:api` ports per feature) paired with a pure-Kotlin **UDF** store (`BaseUdfStore`) and a 1-line AndroidX `UdfViewModel`. Boundaries are verified continuously by **Konsist** (`:konsist:test`) and **Koin** (`KoinGraphTest`).

```mermaid
flowchart TB
    Hosts["androidApp · iosApp (SwiftUI)"] --> Shared["shared (AppShell · NavDisplay · Koin Graph)"]
    Shared --> Pres["feature/*:presentation (Compose UI · BaseUdfStore · 1-line UdfViewModel)"]
    Shared --> Data["feature/*:data (Room Repositories · Gateways · Seeders · Koin DSL)"]
    Pres --> Dom["feature/*:domain (Pure Kotlin: Models · Rules · UseCases · Ports)"]
    Data --> Dom
    Pres -. "cross-feature calls only" .-> Api["feature/*:api (Thin Port Interfaces & DTOs)"]
    Data --> Core["core/* (database · datastore · reminders · backup · lock · ai · designsystem · ui · common)"]
    Pres --> CoreUI["core:designsystem · core:ui · core:common"]
```

<details>
<summary>Module layout (59 Gradle modules + build-logic)</summary>

| Module(s) | Responsibility |
|---|---|
| `androidApp` | Android application entry point, `MainActivity`, manifest, R8 config |
| `iosApp` | SwiftUI iOS host (`iOSApp.swift`, `ContentView.swift`, Xcode project) |
| `shared` | Root `DayloApp`, `AppShell` navigation, `TodayWidget` (Glance), Koin module assembly |
| `feature/*:api` | Thin cross-feature ports (`prayer`, `medicine`, `water`, `expenses`, `bills`, `savings`, `reading`, `notes`, `workout`, `assistant`) |
| `feature/*:domain` | Pure Kotlin models, domain rules, repository interfaces, and explicit Use Cases |
| `feature/*:data` | Room repository implementations, platform gateways, database seeders, DI bindings |
| `feature/*:presentation` | `FooContract` (`State`, `Intent`, `Effect`), `FooStore`, 1-line `FooViewModel`, Compose screens, reminders, EN/AR strings |
| `core/common` | Pure Kotlin `Money`, `AppClock`, `AppConfig`, settings models, `BaseUdfStore` |
| `core/designsystem` | Custom design system: colors, `Daylo*` components, glass tab bar, Readex Pro font, charts, gallery |
| `core/ui` | `UdfViewModel`, `CollectEffects`, `DayloFormat` (numbers, EGP, dates), `AppText`, language switcher |
| `core/database` | Room 3 KMP database, entities, DAOs, migrations, exported JSON schemas (`schemas/`) |
| `core/datastore` | DataStore Preferences settings repository (`device_*` keys excluded from backups) |
| `core/reminders` | Cross-platform reminder planner, Android/iOS schedulers, Strong Alert support |
| `core/backup` | AES-256-GCM / PBKDF2 encrypted export & transactional restore |
| `core/lock` | Biometric / device-credential app lock |
| `core/ai` | Zero-library Gemini Interactions API v1 client, secure `AiKeyStorage`, `AiConfigRepository` |
| `core/testing` | `TestAppClock`, `runStoreTest`, `runViewModelTest`, test fakes |
| `konsist` | Compile/CI architecture boundary & UDF conformance tests |
| `build-logic` | Gradle convention plugins (`daylo.kmp.library`, `daylo.kmp.compose`, `daylo.feature.*`) |

</details>

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Language & Targets** | Kotlin `2.5.0` · Kotlin Multiplatform (Android `minSdk 26` / `targetSdk 37`, iOS SwiftUI) |
| **UI** | Compose Multiplatform `1.13.0` (`foundation` + `ui`, custom design system, Haze `2.2.0` glass bar) |
| **Architecture & State** | Clean Architecture (`:domain` / `:data` / `:presentation`), Pure-Kotlin UDF (`BaseUdfStore`), 1-line `UdfViewModel` |
| **DI & Navigation** | Koin `4.2.2` (pure DSL) · AndroidX Navigation 3 `1.2.0` (`NavDisplay`, per-tab back stacks) |
| **Persistence & Settings** | Room `3.0.3` (KMP bundled SQLite + exported schemas) · DataStore Preferences `1.3.0` |
| **Security & Files** | `cryptography-kotlin` `0.6.0` (AES-256-GCM, PBKDF2) · FileKit `0.17.1` · Keystore / Keychain |
| **Networking (AI)** | Zero-library HTTP (`HttpURLConnection` / `NSURLSession`) · `kotlinx-serialization` `1.13.0` |
| **Android Widget** | Jetpack Glance `1.2.0` (`androidx.glance:glance-appwidget`) |
| **Testing & Tooling** | `kotlin.test`, Turbine `1.2.1`, `coroutines-test`, Konsist `0.18.1`, AGP `9.5.3` |

---

## Getting Started

```bash
# Run all JVM unit tests and Konsist architecture rules
./gradlew jvmTest :konsist:test

# Install Android debug APK on a connected device
./gradlew :androidApp:installDebug

# Build Android debug & release APKs (R8 enabled for release)
./gradlew :androidApp:assembleDebug :androidApp:assembleRelease

# Build the iOS Kotlin framework (Xcode also builds it automatically on Run)
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
```

For iOS, open `iosApp/iosApp.xcodeproj` in Xcode and press **Run**.

<details>
<summary>Optional <code>local.properties</code> configuration (default Gemini key &amp; release signing)</summary>

`local.properties` is gitignored so local secrets never enter version control. You can optionally pre-seed a default Gemini key or configure release APK signing:

```properties
sdk.dir=/path/to/Android/sdk

# Optional: baked into local builds via BuildConfig to auto-seed first launch
daylo.geminiApiKey=YOUR_GEMINI_API_KEY

# Optional: local release APK signing
daylo.storeFile=daylo.jks
daylo.storePassword=YOUR_STORE_PASSWORD
daylo.keyAlias=YOUR_KEY_ALIAS
daylo.keyPassword=YOUR_KEY_PASSWORD
```

</details>

---

## Engineering Rules & Conventions

- **Pure UDF + Thin ViewModel:** Every `*Store` extends `BaseUdfStore<State, Intent, Effect>` and depends only on domain `*UseCase`s and `AppClock`; every `*ViewModel` is a 1-line lifecycle wrapper.
- **No Material Components:** Screens exclusively use `Daylo*` components and `Daylo.colors` / `Daylo.type`.
- **Exact Value Types:** Money uses `Money` (`Long` piasters, never `Double`); workout weights use grams; current time comes from injected `AppClock`.
- **Localized Everywhere:** Visible strings live in both `composeResources/values` (EN) and `values-ar` (AR, with 6-form plurals).
- **Migrations & Backups:** Schema edits increment `DATABASE_VERSION`, add a migration + exported JSON schema + migration test, and register new tables in `BackupDao` / `RoomBackupService`.
- **Regional Conventions:** Egyptian pounds (`EGP`), Arabic-Indic digits in Arabic, metric units (`kg`, `ml`), week starting **Sunday**.

---

## Documentation

| Document | Contents |
|---|---|
| [AGENTS.md](AGENTS.md) | Developer & AI coding guide: commands, layer rules, and step-by-step patterns |
| [docs/FEATURES.md](docs/FEATURES.md) | Detailed feature specs, business rules, database tables, and file maps |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layers, UDF, Koin DI, Navigation 3, reminders, backup, AI, and app lock |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Recorded product and engineering decisions |
| [docs/AI_ASSISTANT_PLAN.md](docs/AI_ASSISTANT_PLAN.md) | End-to-end architecture plan for Strong Medicine Alerts & BYOK Gemini Assistant |
| [`daylo-plan.html`](daylo-plan.html) | Original blueprint and clickable interactive prototype |

---

## Licenses

- **Readex Pro font:** SIL Open Font License 1.1 ([`core/designsystem/OFL-ReadexPro.txt`](core/designsystem/OFL-ReadexPro.txt)).
- **Prayer Takbeer audio:** Trimmed opening Takbeer from [Makkah Azan](https://archive.org/details/MakkahAzan_201711) on Internet Archive — [Public Domain Mark 1.0](https://creativecommons.org/publicdomain/mark/1.0/).
