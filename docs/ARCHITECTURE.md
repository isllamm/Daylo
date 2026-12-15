# Daylo architecture

How the pieces fit together. For the rules and recipes, see [AGENTS.md](../AGENTS.md).

## The big picture

```
 androidApp (MainActivity)          iosApp (SwiftUI ContentView)
          \                               /
           \                             /
            shared: DayloApp → AppShell (tabs, NavDisplay, AppNavigator), appModules() (Koin)
                 |                    |
     feature/*/presentation,data  core/* (database, reminders, backup, lock, ai, design system, ...)
                 \                    /
                feature/*/domain (pure Kotlin)
```

- Both apps are thin. They start the Kotlin app (`initAndroidKoin` / `initIosKoin`) and pass in platform things (the Activity, shared text, notification taps).
- `shared` assembles `appModules()` and draws the app.
- Each `feature/*` is split into strict Gradle modules: `:domain`, `:data`, and `:presentation` (plus `:api` on features shared across tabs).
- `core/*` modules are shared tools. They never import features.

## Layers inside a feature

Gradle dependencies enforce the Clean Architecture dependency rule at compile time (`presentation` -> `domain` <- `data`, and `presentation` cannot see `data`):

| Module | What it holds | May use |
|---|---|---|
| `:domain` (`daylo.feature.domain`) | Models (`Medicine`, `Expense`...), repository/gateway interfaces, explicit Use Cases (`SaveExpenseUseCase`...), pure rule objects (`DoseCalendar`, `BillDates`, `WorkoutRules`) | Pure Kotlin, `core/common`, kotlinx-datetime, coroutines (no Koin/Compose/Room/Android/iOS) |
| `:data` (`daylo.feature.data`) | `Room…Repository` / gateway implementations mapping entities & core services to domain types, `DatabaseSeeder`s, Koin `<Feature>DataModule` (binds repos & domain Use Case factories) | `:domain`, `core/database`, `core/datastore`, `core/backup`, `core/lock`, `core/reminders`, Koin Core |
| `:presentation` (`daylo.feature.presentation`) | `FooContract` (`FooState/Intent/Effect`), `FooStore : BaseUdfStore`, 1-line `FooViewModel : UdfViewModel`, `FooRoute` + `FooScreen`, optional `<Feature>ReminderSource`, `<Feature>PresentationModule` | `:domain`, optional `core/reminders`, `core/ui`, `core/designsystem`, Koin Compose |

Big features also have an `:api` module with small interfaces other features may use (typically implemented in `:data`):

| api module | Used by | Gives |
|---|---|---|
| `feature/medicine/api` (`MedicineToday`, `MedicineAssistantApi`) | Today, Assistant | Today's doses, mark taken, refill warnings, adherence stats & quick create |
| `feature/water/api` (`WaterToday`, `WaterAssistantApi`) | Today, Assistant | Today's water total, recent history & quick add |
| `feature/expenses/api` (`ExpensesToday`, `ExpenseRecorder`, `ExpensesAssistantApi`) | Today, Bills, Assistant | Month total & breakdown, bill payment recording, quick capture |
| `feature/bills/api` (`BillsToday`, `BillsAssistantApi`) | Today, Assistant | Bills due soon, monthly estimate, mark paid |
| `feature/reading/api` (`ReadingToday`, `ReadingAssistantApi`) | Today, Assistant | Current books, yearly count, add pages |
| `feature/notes/api` (`NotesAssistantApi`) | Assistant | Full-text search, tag listing, quick note save |
| `feature/savings/api` (`SavingsAssistantApi`) | Assistant | Savings goals, progress & monthly pace |
| `feature/workout/api` (`WorkoutAssistantApi`) | Assistant | Recent workouts and exercise best weights/reps |
| `feature/assistant/api` (`ReceiptScanner`, `MedicineExtractor`, `NoteOrganizer`) | Expenses, Notes | AI receipt scanning, medicine extraction & note auto-organization |

## Decoupled UDF + MVI

```
 Screen ──onIntent(intent)──▶ ViewModel ──▶ FooStore.handle(intent) ──reduce{ copy(...) }──▶ state (StateFlow)
   ▲                                                │                                             │
   └────────────── draws ◀──────────────────────────┼─────────────────────────────────────────────┘
                                                    └──send(effect)──▶ effects (Channel) ──▶ CollectEffects (navigate, toast)
```

- `BaseUdfStore<S, I, E>` (`core/common/udf/UdfStore.kt`): pure Kotlin, completely decoupled from AndroidX `ViewModel` and Compose.
  - `state: StateFlow<S>`: immutable screen state.
  - `effects: Flow<E>`: buffered one-time events (navigation, toasts).
  - `attach(scope)`: binds `onStart(scope)` and `onIntent(intent)` launching `handle(intent)` into `scope`.
  - `reduce { copy(...) }`: the only way to change state.
  - Consumes only explicit domain `*UseCase`s and `AppClock` (never repositories, gateways, DAOs, or Room).
- `UdfViewModel<S, I, E>(store: BaseUdfStore<S, I, E>)` (`core/ui/UdfViewModel.kt`): thin AndroidX `ViewModel` host attaching `viewModelScope` in `init` and delegating `UdfStore<S, I, E> by store`. Every `FooViewModel` is a 1-line wrapper.

Data flows back from Room by itself: Stores collect Use Case `Flow`s, so after a notification button,
a backup restore or a change on another screen, every open screen updates.

## Dependency injection (Koin 4.2.2)

- Pure Koin DSL modules (zero annotations, zero codegen): each `:core:*` module and each feature `:data` / `:presentation` module defines a top-level `val <name>Module = module { ... }` (with `expect val platform*Module` where Android/iOS/JVM differ).
- `appModules()` (`shared/.../di/AppKoin.kt`) composes all core, feature, and `sharedModule` definitions.
- Multibindings (`ReminderSource`, `DatabaseSeeder`) bind concrete types with `bind Interface::class` and are collected via `getAll<ReminderSource>().toSet()` / `getAll<DatabaseSeeder>().toSet()`.
- ViewModels are resolved in Compose via `koinViewModel()` (parameterized routes pass `key` + `parametersOf(...)`).
- Platform bootstrap: `initAndroidKoin(context)` in `DayloApplication` and `initIosKoin()` in `DayloIos`. Verified on JVM via `KoinGraphTest`.

## Navigation

- Five tabs: **Today, Prayer, Health, Money, Library** (`Tab` in `AppNavigator.kt`). Settings opens from Today (and Prayer settings opens from Prayer).
- Health, Money and Library are hubs with segments: Health = Medicine / Water / Workout,
  Money = Expenses / Bills / Savings, Library = Reading / Notes (`shared/health`, `shared/money`, `shared/library`).
- Every screen is an `AppKey`. `AppNavigator` keeps one back stack per tab; `NavDisplay` (Navigation 3) shows
  Today's stack with the current tab's stack on top. Back leaves a tab, then lands on Today.
- `AppNavigator.Saver` saves the stacks, the tab and the segments (rotation, process death).
- The glass tab bar floats at the bottom; screens add `LocalTabBarInset` to their bottom padding.
- On tablets and in landscape, screens are at most 720 dp wide, centered; the tab bar at most 520 dp.

## Design system (`core/designsystem`)

- Theme: `DayloTheme`, colors in `Daylo.colors` (light and dark), type in `Daylo.type`, the Readex Pro font
  (Latin and Arabic). Section colors: `DayloSection` / `DayloPalette`.
- Components: `DayloText`, `DayloCard`, `DayloTile`, `DayloPillButton`, `DayloTextField`, `DayloAmountField`,
  `DayloStepper`, `DayloSwitchRow`, `DayloChoiceChip`, `DayloSegments`, `DayloDateField`, `DayloTimeField`,
  `DayloListRow`, `DayloTopBar`, `DayloEmptyState`, charts (`DayloBarChart`, `DayloProgressRing`, `DayloStackedBar`),
  `DayloToast`, `GlassTabBar`, icons in `DayloIcons`.
- A gallery of all components opens from Settings in debug builds.

## Language, numbers and dates

- The app language (System / English / Arabic) is a setting. `DayloApp` provides `LocalAppLocale` and flips the
  layout to right-to-left for Arabic.
- `DayloFormat` (`core/ui`) formats numbers, money, dates and times in the app language (Arabic digits in Arabic).
- Text outside screens (notifications) uses `AppText`, which reads strings in the app language.

## Database (`core/database`)

- One Room database, `AppDatabase`, version 8. Entities and DAOs live in one folder per area
  (`medicine/`, `prayer/`, `water/`, `expense/`, `bill/`, `savings/`, `book/`, `note/`, `workout/`, `reminder/`, `category/`).
- Each version change has an `AutoMigration` and a schema file in `core/database/schemas`. Tests:
  `Migration4To5Test`, `Migration5To6Test`, `Migration6To7Test`, `Migration7To8Test` build an old database from the schema file and open it with the new code.
- `DatabaseSeeder`s add built-in rows (expense categories) and run again after a restore.
- Notes have a full-text search index (FTS) kept in sync by triggers.

## Reminders (`core/reminders`)

```
feature ReminderSources ──rules──▶ ReminderPlanner (pure) ──planned list──▶ ReminderScheduler (Android / iOS)
                                         ▲
                              ReminderEngine: plans again on data change, app start, language change,
                              notification button, phone restart, time change
```

- Each feature describes what it wants as `ReminderRule`s (daily times, exact calendar dates via `ReminderSchedule.ExactDates`, or every N minutes between two times),
  with an optional follow-up and buttons (Taken, Prayed, Snooze, Skip, Stop).
- `MedicineReminderSource` routes medicines with `strongAlert` to `ReminderChannel.MedicineAlert`:
  `AlarmManager.setAlarmClock` + `MedicineAlertActivity` full-screen lockscreen alarm on Android (with 60 s auto-silence),
  and `UNNotificationInterruptionLevelTimeSensitive` on iOS. `DueDoseBannerHost` (`shared/alerts/`) surfaces an
  offline-local due-dose banner above `GlassTabBar`.
- `PrayerReminderSource` computes exact 14-day prayer schedules (`ExactDates`) and routes Takbeer alerts to
  `ReminderChannel.PrayerAlert` (`PrayerAlarmService` foreground service on Android playing bundled `prayer_takbeer.ogg`
  over `AudioAttributes.USAGE_ALARM` so it rings aloud even when the ringer is in Silent/Vibrate mode, and
  `UNNotificationInterruptionLevelTimeSensitive` with bundled `prayer_takbeer.caf` on iOS).
- `ReminderPlanner` turns rules into exact times. It is pure and fully unit tested.
- Android: one exact alarm per reminder (`AlarmManager`), planned 3 days ahead; receivers re-plan after a restart.
- iOS: `UNUserNotificationCenter`, at most 64 waiting notifications, so the planner fills a budget
  (medicine first) 14 days ahead; background refresh tops it up.
- Notification buttons call back into `ReminderEngine.onAction`, which asks the owning feature to act
  (for example mark a dose taken).

## Backup (`core/backup`)

- One file with everything: all tables and the settings (except keys starting with `device_`).
- Locked with a passphrase you type each time (at least 8 characters, never stored):
  PBKDF2-HMAC-SHA256 (600,000 rounds) makes an AES-256-GCM key.
  File layout: `DAYLOBK` · format byte · rounds · salt · IV + data + tag. The header is checked by GCM too.
- Restore replaces everything in one transaction, then the screens update by themselves.
- Receipt photos are **not** in the backup file (only their file names). See [DECISIONS.md](DECISIONS.md).
- A monthly backup reminder can be turned off.

## AI Assistant (`core/ai` & `feature/assistant`)

- `core/ai`: zero-library KMP Interactions API v1 client (`GeminiAiClient`) targeting `gemini-3.5-flash-lite` (default)
  and `gemini-4-hydrogen` (with automatic Flash-Lite fallback on timeouts or 5xx demand spikes) over `HttpURLConnection` (Android/JVM) and `NSURLSession` (iOS), storing the user's
  Google AI Studio key in Android Keystore (AES-256-GCM) or Apple Keychain (`AiKeyStorage`) and settings under
  `device_ai_*` DataStore keys (excluded from backups). Always sets `store = false`.
- `feature/assistant`: pure UDF Assistant store/screen reachable from every root tab header, Preview & Confirm cards
  before any write, receipt & medicine photo extraction (`ReceiptScanner`, `MedicineExtractor`), note organizer
  (`NoteOrganizer`), and stateless multi-turn read-only local tool calling (`LocalToolExecutor`, max 4 hops) gated
  strictly by per-area `AiScope` toggles.

## App lock (`core/lock`)

- `AppLock` decides the state: `Checking` (setting not read yet), `Locked`, `Open`.
- It locks when the app starts and when you come back after more than 30 seconds away. The unlock prompt
  itself, the share sheet and the photo picker don't count as "away".
- `DayloApp` keeps the app composed under `LockCover`, so unlocking returns to the same screen. While covered,
  touches are blocked and screen readers can't read the app underneath.
- The prompt is the phone's own: Android `BiometricPrompt` (fingerprint, face or PIN/pattern/password, Android 10+);
  iOS `LocalAuthentication` (Face ID / Touch ID / passcode).
- Turning it on in Settings asks once first, so you can't lock yourself out. The setting is per phone (`device_app_lock`).
- Recent apps preview: hidden on Android 13+; on iOS the app switcher shows a plain screen while the lock is on.

## Home-screen widget (Android)

- `TodaySummarySource` (common code) combines `MedicineToday`, `PrayerToday`, `WaterToday`, `BillsToday` and `AppLock.isOn` for
  today's date (checked every minute) into a plain `TodaySummary`; `TodayWidgetTexts` turns it into text in the app language.
- `TodayWidget` (Glance, `shared/src/androidMain`) draws it. `DayloApplication` implements `WidgetHost` so the widget
  reaches `todaySummary` and `appText`, and calls `TodayWidget.keepUpdated(...)` so data changes redraw it. Android also redraws it every 30 minutes.

## Sharing into Daylo (Android)

Text shared from another app (`ACTION_SEND`, text/plain) reaches `MainActivity`, then `AppShell`'s `ShareViewModel`
saves it as a note (or a link note when it is a URL) and opens it. The iOS share extension is not built yet.

## Platform entry points

| Android | iOS |
|---|---|
| `DayloApplication` starts Koin (`initAndroidKoin`), starts reminders and keeps the widget updated | `iOSApp.swift` `AppDelegate` calls `DayloIos.start()` |
| `MainActivity` attaches the bridges (notification permission, backup files, unlock prompt) and reads shares | `ContentView.swift` hosts `MainViewController`, covers the app switcher preview |
| Receivers: alarm, notification buttons, boot, time change | `DayloIos.handleNotificationResponse`, `refreshReminders` (background refresh) |
