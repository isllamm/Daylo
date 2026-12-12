# Daylo: guide for AI coding tools

Read this file first. It explains what Daylo is, how the code is built, and the rules every change must follow.
More detail:

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): layers, modules, MVI, dependency injection, navigation, reminders, backup, app lock.
- [docs/FEATURES.md](docs/FEATURES.md): every feature, its screens, its data and its rules, with file paths.
- [docs/DECISIONS.md](docs/DECISIONS.md): product choices already made. Don't undo them without asking the owner.
- [daylo-plan.html](daylo-plan.html): the original plan and a clickable prototype (open in a browser).

## What Daylo is

A personal helper app for one person, on Android and iOS. It covers medicine, water, workouts, expenses, bills,
savings, reading, notes and links. All data stays on the phone. There is no server, no account, no analytics.
The app is in English and Arabic (Arabic is right-to-left and uses Arabic digits). Money is Egyptian pounds (EGP).

## Tech stack

| Part | Choice |
|---|---|
| Language | Kotlin 2.5, Kotlin Multiplatform (Android + iOS from one codebase) |
| UI | Compose Multiplatform 1.13, foundation + ui only. **No Material.** Daylo's own design system |
| Architecture | Clean layers (data / domain / presentation), MVI per screen, one Gradle module per feature |
| Dependency injection | Metro (compile-time) + metrox-viewmodel |
| Database | Room 3 (KMP, bundled SQLite), schemas exported to `core/database/schemas` |
| Settings | DataStore Preferences |
| Navigation | Navigation 3 (`NavDisplay` with a back stack per tab) |
| Dates | kotlinx-datetime, `kotlin.time.Instant` |
| Files | FileKit (backup file, receipt photos) |
| Android widget | Glance 1.2 (`androidx.glance:glance-appwidget`), in `shared/src/androidMain` |
| Encryption | cryptography-kotlin (AES-256-GCM, PBKDF2) |
| Tests | kotlin.test, Turbine, coroutines-test, Konsist (architecture rules) |
| Android | minSdk 26, targetSdk 37, AGP 9 |
| iOS | SwiftUI host in `iosApp`, Kotlin framework from `shared` |

## Commands

```bash
# All unit tests (they run on the JVM) and the architecture rules
./gradlew jvmTest :konsist:test

# One module's tests
./gradlew :feature:workout:jvmTest

# Android debug app
./gradlew :androidApp:assembleDebug

# Android release app (R8 on)
./gradlew :androidApp:assembleRelease

# iOS framework (Xcode also builds it by itself when you press Run)
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
```

iOS app: open `iosApp/iosApp.xcodeproj` in Xcode and press Run.

Test results are in `<module>/build/test-results/jvmTest/*.xml`.

## Where things are

```
androidApp/          Android app: MainActivity, Application, manifest, R8 rules
iosApp/              iOS app: SwiftUI host (ContentView.swift, iOSApp.swift), Info.plist
shared/              App shell: DayloApp, AppShell (tabs + NavDisplay), AppNavigator, hubs, the app graph
core/common/         Plain Kotlin: Money, AppClock, AppConfig, settings models
core/designsystem/   Daylo's look: theme, colors, fonts, components (Daylo*), glass tab bar, charts, gallery
core/ui/             MviViewModel, CollectEffects, DayloFormat (numbers, money, dates), AppText, app language
core/database/       Room database, entities and DAOs (one folder per area), migrations, schemas
core/datastore/      Settings repository on DataStore
core/reminders/      Reminder planner + Android/iOS schedulers + notification permission
core/backup/         Encrypted backup file: export, restore, monthly reminder
core/lock/           App lock (fingerprint / face / screen lock)
core/testing/        Test helpers: TestAppClock, runViewModelTest, fakes
feature/<name>/      One feature. Big features are split into api/ (small interfaces) and impl/
konsist/             Architecture rules, run as tests
build-logic/         Gradle convention plugins (daylo.kmp.library, daylo.kmp.compose, daylo.feature)
```

Inside a feature (`feature/<name>` or `feature/<name>/impl`), code is in `src/commonMain/kotlin/app/daylo/feature/<name>/...`:

- `domain/`: models, the repository interface, use cases, pure rules. Plain Kotlin only.
- `data/`: the Room (or DataStore) implementation of the repository.
- `presentation/`: `FooViewModel` (with `FooState`, `FooIntent`, `FooEffect`) and `FooScreen` composables.
- `reminders/`: a `ReminderSource` if the feature sends notifications.
- Strings: `src/commonMain/composeResources/values/strings.xml` (English) and `values-ar/strings.xml` (Arabic).
- Tests: `src/commonTest/kotlin/...` (and `src/jvmTest` for real-database tests).

## Rules (checked by Konsist or by review)

1. **MVI for every screen.** A `FooViewModel` extends `MviViewModel<FooState, FooIntent, FooEffect>`.
   - The screen only draws `state` and calls `onIntent(...)`.
   - State changes only through `reduce { copy(...) }` inside the ViewModel.
   - One-time events (navigate, toast) are effects sent with `send(...)` and collected with `CollectEffects`.
2. **ViewModels don't import Compose UI or Room.** They talk to repository interfaces and use cases.
3. **Domain code is plain Kotlin.** No Android, iOS, Compose or Room imports in `domain/`.
4. **Features don't import each other.** One feature may use another only through its `api` module
   (for example Today uses `feature/medicine/api`). `core` never imports features or `shared`.
5. **No Material.** Use `Daylo*` components from `core/designsystem` and `Daylo.colors` / `Daylo.type`.
6. **Money is `Money`** (a `Long` of piasters: EGP 12.50 is `Money(1250)`). Never `Double` or `Float` for money.
7. **Time comes from `AppClock`** (injected), never `Clock.System` in domain or ViewModels, so tests control "now".
   The week starts on Sunday (`AppConfig.firstDayOfWeek`).
8. **Every visible text is a string resource** in both `values` and `values-ar`.
   Arabic plurals need `zero, one, two, few, many, other`. Separators like `" · "` go in code, not in XML.
   Use a typographic apostrophe (’) in English strings.
9. **Every database change** gets a new version in `AppDatabase.kt` (`DATABASE_VERSION`), an `AutoMigration`
   (or a manual one), the generated schema JSON in `core/database/schemas` (commit it), and a migration test
   in `core/database/src/jvmTest` (see `Migration5To6Test.kt`).
10. **Backup includes all data.** A new table must be added to `BackupDao`, `BackupSnapshot` (with a default
    value so old files still open) and `RoomBackupService`, and to `RoomBackupServiceTest`.
11. **Settings that belong to one phone** (not restored from a backup) use a DataStore key starting with `device_`.
12. A new ViewModel must be added to the list in `konsist/.../ArchitectureTest.kt` (`rulesSeeTheWholeApp`).

## How to add things

### A new screen in an existing feature

1. In `presentation/`, write `FooState` (data class), `FooIntent` and `FooEffect` (sealed interfaces) and `FooViewModel`.
2. Plain ViewModel:
   ```kotlin
   @Inject
   @ViewModelKey
   @ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
   class FooViewModel(private val repository: FooRepository) : MviViewModel<FooState, FooIntent, FooEffect>(FooState())
   ```
   In the screen: `viewModel: FooViewModel = metroViewModel()`.
3. ViewModel with an argument (like an id): use `@AssistedInject` and a factory:
   ```kotlin
   @AssistedInject
   class FooViewModel(@Assisted private val fooId: Long?, ...) : MviViewModel<...>(...) {
       @AssistedFactory
       @ManualViewModelAssistedFactoryKey
       @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
       fun interface Factory : ManualViewModelAssistedFactory {
           fun create(fooId: Long?): FooViewModel
       }
   }
   ```
   In the screen: `assistedMetroViewModel<FooViewModel, FooViewModel.Factory>(key = "foo-$fooId") { create(fooId) }`.
4. Write `FooRoute(...)` (gets the ViewModel, collects effects, calls back to navigation) and `FooScreen(state, onIntent)`.
5. Add a key to `AppKey` in `shared/.../navigation/AppNavigator.kt` (with a unique `id`), and an `entry<AppKey.Foo>` in `AppShell.kt`.
   Add the key to `AppNavigatorTest` so it survives the saver.
6. Add the ViewModel name to the Konsist list. Add a ViewModel test.

### Text fields in edit screens

Edit screens keep the text in `TextFieldState` and send it to the ViewModel:
```kotlin
val name = remember(state.formVersion) { TextFieldState(state.name) }
LaunchedEffect(name) { snapshotFlow { name.text.toString() }.collect { onIntent(FooIntent.Name(it)) } }
```
`formVersion` goes up when saved data finishes loading, so the field starts with that text.

### A repository

```kotlin
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class RoomFooRepository(private val dao: FooDao, private val clock: AppClock) : FooRepository
```
Dates are stored as epoch days (`LocalDate.toEpochDays()`), moments as epoch milliseconds.

### Reminders for a feature

Implement `ReminderSource` (in `core/reminders`) and contribute it with
`@ContributesIntoSet(AppScope::class, binding = binding<ReminderSource>())`. Return `ReminderRule`s; the planner
and the platform schedulers do the rest. Emit on `changes` when the data changes.

## Testing

- ViewModel tests use `runViewModelTest { ... }` and in-memory fakes of the repository interfaces.
- Use `TestAppClock(LocalDateTime(...))` and move time with `clock.instant += 5.minutes`.
- Effects: `viewModel.effects.test { ...; assertEquals<FooEffect>(FooEffect.Saved, awaitItem()) }` (Turbine).
  Effects are buffered, so earlier effects arrive first.
- Real SQL is tested on the JVM with `Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)`.

## Things to know before changing code

- Don't run or boot the Android emulator unless the owner asks: it is too heavy for their machine. Building is fine.
- Don't add libraries without the owner's OK.
- Never add AI tools as co-authors in commits.
- `local.properties` is not in git. Don't commit secrets.
- The repo is public.
