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
| Architecture | Clean layers (`:domain` / `:data` / `:presentation` Gradle modules per feature), pure-Kotlin UDF (`BaseUdfStore`) + thin `UdfViewModel` |
| Dependency injection | Koin 4.2.2 (pure DSL modules in `appModules()`, `koinViewModel()`) |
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
core/common/         Plain Kotlin: Money, AppClock, AppConfig, settings models, UDF (BaseUdfStore)
core/designsystem/   Daylo's look: theme, colors, fonts, components (Daylo*), glass tab bar, charts, gallery
core/ui/             UdfViewModel, CollectEffects, DayloFormat (numbers, money, dates), AppText, app language, uiModule
core/database/       Room database, entities and DAOs (one folder per area), migrations, schemas, databaseModule
core/datastore/      Settings repository on DataStore, dataStoreModule
core/reminders/      Reminder planner + Android/iOS schedulers + notification permission, remindersModule
core/backup/         Encrypted backup file: export, restore, monthly reminder, backupModule
core/lock/           App lock (fingerprint / face / screen lock), lockModule
core/testing/        Test helpers: TestAppClock, runStoreTest, runViewModelTest, fakes
feature/<name>/      Split into domain/, data/, presentation/ (plus api/ on medicine, water, expenses, bills, reading)
konsist/             Architecture rules, run as tests (including store/viewmodel & layer boundary checks)
build-logic/         Gradle convention plugins (daylo.kmp.library, daylo.kmp.compose, daylo.feature.{domain,data,presentation})
```

Each feature has strict compile-time Gradle modules under `feature/<name>/` (`src/commonMain/kotlin/app/daylo/feature/<name>/<layer>/...`):

- `:domain` (`daylo.feature.domain`): `model/`, `repository/`, `rules/`, `usecase/`. Pure Kotlin only (no Koin, Compose, Android, iOS, or Room).
- `:data` (`daylo.feature.data`): `Room…Repository` / gateway implementations, `DatabaseSeeder`s, and `di/<Feature>DataModule` (Koin DSL binding repositories and factories for domain use cases).
- `:presentation` (`daylo.feature.presentation`): `FooContract` (`FooState`, `FooIntent`, `FooEffect`), `FooStore : BaseUdfStore`, 1-line `FooViewModel : UdfViewModel`, `FooRoute` / `FooScreen`, `reminders/<Feature>ReminderSource`, `di/<Feature>PresentationModule`, and strings in `composeResources/values*/strings.xml`.
- Tests: `src/commonTest/kotlin/...` (`runStoreTest` for Stores + domain tests; `src/jvmTest` for real-database and `KoinGraphTest`).

## Rules (checked by Konsist or by review)

1. **Pure UDF + thin ViewModel for every screen.**
   - `FooStore` extends `BaseUdfStore<FooState, FooIntent, FooEffect>` (`core/common`), takes only domain `*UseCase`s and `AppClock` (never repositories, gateways, DAOs, Compose UI, Lifecycle, Koin, or Room).
   - The screen draws `state` and calls `onIntent(...)`; state changes only through `reduce { copy(...) }`; one-time events go through `send(...)` + `CollectEffects`.
   - `FooViewModel(store: FooStore) : UdfViewModel<FooState, FooIntent, FooEffect>(store)` is a 1-line AndroidX lifecycle/SavedState wrapper with zero properties, functions, or `init` blocks.
2. **ViewModels and Stores don't import Compose UI, Room, Data, or Koin.** Stores talk only to domain Use Cases.
3. **Domain code is pure Kotlin.** No Koin, Android, iOS, Compose, Room, DataStore, or platform-infra imports in `:domain`.
4. **Presentation never depends on Data.** Presentation imports only `:domain` (plus optional `:core:reminders` for `ReminderSource`), `:core:common`, `:core:ui`, `:core:designsystem`.
5. **Features don't import each other.** One feature may use another only through its `:api` module
   (for example Today uses `feature/medicine/api`). `core` never imports features or `shared`.
6. **No Material.** Use `Daylo*` components from `core/designsystem` and `Daylo.colors` / `Daylo.type`.
7. **Money is `Money`** (a `Long` of piasters: EGP 12.50 is `Money(1250)`). Never `Double` or `Float` for money.
8. **Time comes from `AppClock`** (injected), never `Clock.System` in domain or Stores, so tests control "now".
   The week starts on Sunday (`AppConfig.firstDayOfWeek`).
9. **Every visible text is a string resource** in both `values` and `values-ar`.
   Arabic plurals need `zero, one, two, few, many, other`. Separators like `" · "` go in code, not in XML.
   Use a typographic apostrophe (’) in English strings.
10. **Every database change** gets a new version in `AppDatabase.kt` (`DATABASE_VERSION`), an `AutoMigration`
    (or a manual one), the generated schema JSON in `core/database/schemas` (commit it), and a migration test
    in `core/database/src/jvmTest` (see `Migration5To6Test.kt`).
11. **Backup includes all data.** A new table must be added to `BackupDao`, `BackupSnapshot` (with a default
    value so old files still open) and `RoomBackupService`, and to `RoomBackupServiceTest`.
12. **Settings that belong to one phone** (not restored from a backup) use a DataStore key starting with `device_`.
13. Any new `*ViewModel` and `*Store` must be added to `rulesSeeTheWholeApp` in `konsist/.../ArchitectureTest.kt`, and wired into Koin + `KoinGraphTest`.

## How to add things

### A new screen in an existing feature

1. In `:domain/usecase/`, add explicit Use Cases for the screen's reads/writes and register them as `factory { ... }` in `:data/di/<Feature>DataModule.kt`.
2. In `:presentation/`, write `FooContract.kt` (`FooState` data class, `FooIntent` and `FooEffect` sealed interfaces), `FooStore : BaseUdfStore<FooState, FooIntent, FooEffect>`, and 1-line `class FooViewModel(store: FooStore) : UdfViewModel<FooState, FooIntent, FooEffect>(store)`.
3. Register in `<Feature>PresentationModule.kt`:
   ```kotlin
   factory { FooStore(...) }
   viewModel { FooViewModel(get()) }
   ```
   Or with an argument (like `fooId: Long?`):
   ```kotlin
   viewModel { params ->
       FooViewModel(FooStore(fooId = params.getOrNull<Long>(), ...))
   }
   ```
   In the screen: `viewModel: FooViewModel = koinViewModel()` (or `koinViewModel(key = "foo-$fooId") { parametersOf(fooId) }`).
4. Write `FooRoute(...)` (gets the ViewModel, collects effects, calls back to navigation) and `FooScreen(state, onIntent)`.
5. Add a key to `AppKey` in `shared/.../navigation/AppNavigator.kt` (with a unique `id`), and an `entry<AppKey.Foo>` in `AppShell.kt`.
   Add the key to `AppNavigatorTest` so it survives the saver.
6. Add `"Foo"` to the `prefixes` list in `konsist/.../ArchitectureTest.kt` (`rulesSeeTheWholeApp`), add it to `KoinGraphTest`, and add a `FooStoreTest` using `runStoreTest`.

### Text fields in edit screens

Edit screens keep the text in `TextFieldState` and send it to the Store via the ViewModel:
```kotlin
val name = remember(state.formVersion) { TextFieldState(state.name) }
LaunchedEffect(name) { snapshotFlow { name.text.toString() }.collect { onIntent(FooIntent.Name(it)) } }
```
`formVersion` goes up when saved data finishes loading, so the field starts with that text.

### A repository

In `:data/repository/`:
```kotlin
class RoomFooRepository(private val dao: FooDao, private val clock: AppClock) : FooRepository
```
Bound in `:data/di/<Feature>DataModule.kt`:
```kotlin
single<FooRepository> { RoomFooRepository(get(), get()) }
```
Dates are stored as epoch days (`LocalDate.toEpochDays()`), moments as epoch milliseconds.

### Reminders for a feature

Implement `ReminderSource` (in `core/reminders`) in `:presentation/reminders/` and bind it in `<Feature>PresentationModule.kt` with `single { FooReminderSource(...) } bind ReminderSource::class` (preserving the concrete type so Koin `getAll<ReminderSource>()` keeps all sources). Return `ReminderRule`s; the planner and the platform schedulers do the rest. Emit on `changes` when the data changes.

## Testing

- Store unit tests use `runStoreTest { val store = store(...).apply { attach(backgroundScope) }; ... }` and in-memory fakes of the domain repository/gateway interfaces.
- Use `TestAppClock(LocalDateTime(...))` and move time with `clock.instant += 5.minutes`.
- Effects: `store.effects.test { ...; assertEquals<FooEffect>(FooEffect.Saved, awaitItem()) }` (Turbine).
  Effects are buffered, so earlier effects arrive first.
- Real SQL is tested on the JVM with `Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)`.
- Full DI wiring is verified on JVM by `shared/.../di/KoinGraphTest.kt`.

## Things to know before changing code

- Don't run or boot the Android emulator unless the owner asks: it is too heavy for their machine. Building is fine.
- Don't add libraries without the owner's OK.
- Never add AI tools as co-authors in commits.
- `local.properties` is not in git. Don't commit secrets.
- The repo is public.
