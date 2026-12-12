# Daylo

A personal helper app for Android and iOS: medicine, water, workouts, reading, savings, bills, expenses, links and notes.
Everything stays on the phone. English and Arabic.

Built with Kotlin Multiplatform and Compose Multiplatform. One codebase, two apps.

The full plan and a clickable prototype are in [`daylo-plan.html`](daylo-plan.html). Open it in a browser.

## Docs

| File | For |
|---|---|
| [AGENTS.md](AGENTS.md) | Start here (people and AI coding tools): stack, commands, rules, how to add a screen |
| [docs/FEATURES.md](docs/FEATURES.md) | What every feature does, its rules, and where its code is |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | How the parts fit: MVI, DI, navigation, database, reminders, backup, app lock |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Choices already made, and what is waiting for a decision |

## Features

- **Today:** doses, water, bills due, month spending and your book, on one screen.
- **Health:** medicine with reminders and stock, water with a goal and reminders, workouts with a two-tap repeat set, rest timer and progress chart.
- **Money:** expenses with categories and receipt photos, bills and subscriptions that become expenses when paid, savings goals.
- **Library:** books you read, notes and links with tags and search (Arabic too). Share text into Daylo on Android.
- **Widget (Android):** "Daylo today" on the home screen: next dose, water and bills due.
- **Settings:** language, theme, app lock (fingerprint, face or screen lock), reminders, encrypted backup.

## Run it

Android:

```bash
./gradlew :androidApp:installDebug
```

iOS: open `iosApp/iosApp.xcodeproj` in Xcode and press Run. Xcode builds the Kotlin part for you.

Tests and rules:

```bash
./gradlew jvmTest :konsist:test
```

## How the code is laid out

| Module | What is in it |
|---|---|
| `androidApp` | The Android app (one Activity) |
| `iosApp` | The iOS app (SwiftUI wrapper) |
| `shared` | App shell: tabs, navigation, the dependency graph |
| `feature/*` | One folder per feature. Features never import each other |
| `core/common` | Plain Kotlin: Money, clock, settings models |
| `core/designsystem` | Daylo's own look: colors, Readex Pro font, components, glass tab bar |
| `core/ui` | MVI base class, number/money/date formatting, app language |
| `core/database` | Room database |
| `core/datastore` | Saved settings |
| `core/reminders` | Reminder planner and the Android / iOS notification schedulers |
| `core/backup` | Encrypted backup file: export and restore |
| `core/lock` | App lock with the phone's fingerprint, face or screen lock |
| `core/testing` | Test helpers |
| `konsist` | Architecture rules, checked on every build in CI |
| `build-logic` | Shared Gradle setup |

## Rules

- Every screen is MVI: `FooState`, `FooIntent`, `FooEffect` in `FooContract.kt`, and a `FooViewModel` that extends `MviViewModel`.
- No Material. Use components from `core/designsystem`.
- Money is `Money` (piasters in a `Long`), never `Double`.
- Every text the user sees is in `composeResources/values` (English) and `values-ar` (Arabic).
- Each database change gets a new version, a migration and a schema file in `core/database/schemas`.

## Fixed choices

Egyptian pounds (EGP), Arabic-Indic digits in Arabic, kg and ml, week starts Sunday.

## Licenses

Readex Pro font: SIL Open Font License 1.1 (`core/designsystem/OFL-ReadexPro.txt`).
