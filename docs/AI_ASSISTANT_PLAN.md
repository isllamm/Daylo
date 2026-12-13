# Daylo AI Assistant & Strong Medicine Alerts — End-to-End Plan

> Status: **Implemented** (Phases 1–4 implemented & verified).
> Companion docs: [ARCHITECTURE.md](ARCHITECTURE.md) · [FEATURES.md](FEATURES.md) · [DECISIONS.md](DECISIONS.md) · [AGENTS.md](../AGENTS.md)

---

## 1. Overview & Design Principles

Daylo adds two tightly integrated capabilities that turn the app into a reliable daily helper without sacrificing speed, privacy, or Clean Architecture:

1. **100% Offline-Reliable Local Alert Core (Medicine Strong Alerts + Proactive In-App Strip)**
   - Critical dose alarms, lockscreen full-screen alerts (Android), Time-Sensitive alerts (iOS), and an in-app due-dose banner run **completely locally** via Room and native OS schedulers.
   - Zero dependency on internet connectivity, API keys, or free-tier rate limits — a medicine alert can never fail or arrive late because of the network.

2. **Opt-In Free-Tier Gemini Personal Assistant (BYOK, All Over the App)**
   - A context-aware personal assistant powered by Google's free-tier Gemini API (`gemini-4-hydrogen` with `gemini-3.5-flash-lite` fallback), accessible from all four root tabs (**Today**, **Health**, **Money**, **Library**) and embedded where it removes friction (receipt photos, medicine box/prescription scanning, note/link tagging).
   - Speaks both **English and Arabic (RTL)** fluently (plus Egyptian Arabic / Franco-Arabic natural-language input), formats currency in **EGP (`Money` piasters)**, and follows Daylo's **Sunday-start week**.
   - **Confirm-before-write safety:** AI suggestions and extracted actions never mutate Room data silently — the user always reviews a **Preview & Confirm card** first.
   - **Zero new third-party dependencies:** built on existing `kotlinx-serialization-json` and `kotlinx-coroutines-core` over a tiny `expect`/`actual` native HTTP transport (`HttpURLConnection` on Android/JVM, `NSURLSession` on iOS).

### Required Update to [DECISIONS.md](DECISIONS.md) (Owner Approval Required Before Phase 2)
Daylo's current whole-app rule states *"Local only: no server, no account, no analytics, no ads."* Enabling Gemini requires updating that decision to:
- **Local-first by default, opt-in BYOK cloud AI:** All personal data stays on the phone; Daylo adds `INTERNET` + `ACCESS_NETWORK_STATE` permissions on Android and connects **only** when the user enables AI and pastes their own Google AI Studio API key in **Settings → AI Assistant**. When disabled or unconfigured, zero network calls are made.

---

## 2. Gemini API & Security Specification

### Models (Verified Late-2026 Current Lineup)
Legacy models (`gemini-2.5-*`, `gemini-2.0-*`, `gemini-1.5-*`, `gemini-3.x-flash`) are deprecated or shut down. Daylo targets:
- **Default (`AiModel.Hydrogen`):** `gemini-4-hydrogen` — 1M context window, fast multimodal (text + JPEG images), structured JSON output, and multi-step tool calling.
- **Fast/Lite fallback (`AiModel.Lite`):** `gemini-3.5-flash-lite` — fastest, lightest throughput for quick capture, note tagging, or automatic/manual fallback if `gemini-4-hydrogen` hits free-tier quotas.

### Endpoint, Headers & Request Contract
- **Endpoint:** `POST https://generativelanguage.googleapis.com/v1/interactions`
- **Headers:**
  - `x-goog-api-key: <user-key>`
  - `Content-Type: application/json`
  - `Api-Revision: 2026-05-20`
- **Payload rules (`Interactions API v1`):**
  - `"store": false` on every request so Google does not retain server-side interaction state.
  - Because `"store": false` disables `previous_interaction_id`, multi-turn conversation and tool-calling loops replay `user_input` plus exact model-returned steps (`thought` including `signature`, `function_call`, and `function_result`) in order.
  - `"system_instruction"`: plain string re-sent on every request (interaction-scoped); enforces `LocalAppLocale` language (`en` / `ar`), EGP currency, Sunday-start week, and **strict medical safety** (scheduling, logging, and adherence summaries only — never medical diagnosis or dosage recommendations).
  - `"generation_config"`:
    - `gemini-4-hydrogen`: `{"thinking_level": "low"}` *(never send `"minimal"`, which Hydrogen rejects)*.
    - `gemini-3.5-flash-lite`: `{"thinking_level": "minimal"}`.
    - **Never send** `temperature`, `top_p`, or `top_k`.
    - **Omit** `max_output_tokens` (or never cap below `32,768`).
  - **Structured output** (for receipt scanning, medicine extraction, quick capture):
    - Top-level `"response_format": { "type": "text", "mime_type": "application/json", "schema": { ... } }`.
  - **Multimodal vision** (receipts & medicine boxes/prescriptions):
    - Base64 JPEG content block inside `user_input.content`: `{"type": "image", "mime_type": "image/jpeg", "data": "<base64>"}`.
  - **Local tool calling**:
    - Tools declared as `{"type": "function", "name": "...", "description": "...", "parameters": { ... }}`.
    - Tool execution results sent back as `{"type": "function_result", "name": "...", "call_id": "...", "result": [{"type": "text", "text": "<json>"}]}` (capped at **4 tool hops per user turn**).

### API Key Storage & Privacy Controls
- **Zero secrets in repo/APK/backups:** The repo is public; keys are pasted by the user at runtime in Settings and never stored in code, `local.properties`, or `strings.xml`.
- **Platform secure storage (`AiKeyStorage`):**
  - **Android:** AES-256-GCM key in Android Keystore wrapping the API key in private `SharedPreferences` (`daylo_ai_secure`), completely outside DataStore and `RoomBackupService`.
  - **iOS:** Apple Keychain item (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`, never synced or backed up).
  - **JVM tests:** in-memory fake/test implementation.
- **Backup exclusion (`AGENTS.md` rule 12):** AI preference keys in DataStore use the `device_ai_` prefix (`device_ai_enabled`, `device_ai_model`, `device_ai_scopes`), so `RoomBackupService` automatically excludes them from backup exports.
- **Per-area privacy scopes (`AiScope`):** Separate Settings toggles control which data areas the Assistant may read via local tools: `Medicine`, `Water`, `Workout`, `Expenses`, `Bills`, `Savings`, `Reading`, `Notes`.
- **Free-tier transparency & error handling:**
  - Settings clearly explains Google AI Studio Free Tier terms (Google may use unpaid-tier prompts/outputs to improve products; all requests are strictly user-triggered).
  - Map HTTP & network errors cleanly to `AiError`: `Disabled`, `MissingApiKey`, `Offline`, `InvalidApiKey` (`401`/`403`), `RateLimited` (`429 RESOURCE_EXHAUSTED` with retry hint + one-tap switch to `gemini-3.5-flash-lite`), `BlockedBySafety`, `Timeout`, `InvalidResponse`, `ServerError`.

---

## 3. Architecture & Module Map (Clean Architecture + Konsist)

Every new module and symbol obeys [ARCHITECTURE.md](ARCHITECTURE.md) and [ArchitectureTest.kt](../konsist/src/test/kotlin/app/daylo/konsist/ArchitectureTest.kt):

```mermaid
flowchart TD
    shared["shared (DayloApp, AppShell, AppNavigator, Hubs, AppKoin)"]
    coreCommon["core/common (Money, AppClock, BaseUdfStore)"]
    coreAi["core/ai (GeminiAiClient, AiHttpTransport, AiKeyStorage, aiModule)"]
    coreReminders["core/reminders (ReminderEngine, MedicineAlertActivity, TimeSensitive)"]
    coreUi["core/ui & core/designsystem (UdfViewModel, Daylo* components, DayloIcons)"]

    asstApi["feature/assistant/api (ReceiptScanner, MedicineExtractor, NoteOrganizer)"]
    asstDomain["feature/assistant/domain (Pure Kotlin: Models, PromptGuardrails, UseCases)"]
    asstData["feature/assistant/data (GeminiAssistantGateway, LocalTools, AssistantDataModule)"]
    asstPres["feature/assistant/presentation (AssistantStore/VM, AiSettingsStore/VM, Daylo* UI)"]

    medApi["feature/medicine/api"]
    waterApi["feature/water/api"]
    expApi["feature/expenses/api"]
    billsApi["feature/bills/api"]
    readApi["feature/reading/api"]
    notesApi["feature/notes/api (new)"]
    savApi["feature/savings/api (new)"]
    workApi["feature/workout/api (new)"]

    shared --> asstPres
    shared --> asstData
    shared --> coreAi
    shared --> coreReminders

    asstPres --> asstDomain
    asstPres --> coreUi
    asstData --> asstDomain
    asstData --> asstApi
    asstData --> coreAi
    asstData --> medApi
    asstData --> waterApi
    asstData --> expApi
    asstData --> billsApi
    asstData --> readApi
    asstData --> notesApi
    asstData --> savApi
    asstData --> workApi

    asstDomain --> coreCommon
    asstApi --> coreCommon
    coreAi --> coreCommon
```

### Key Architectural Rules Preserved
1. **Strict layer separation:**
   - `:feature:assistant:domain` is 100% pure Kotlin (imports only `:core:common`, `kotlinx-datetime`, `kotlinx-coroutines` — zero Koin, Compose, HTTP, Room, DataStore, or `:core:ai`).
   - `:feature:assistant:presentation` imports only `:domain`, `:core:common`, `:core:ui`, `:core:designsystem` — never `:data`, `:core:ai`, `:core:database`, or `:core:datastore`.
   - `feature/expenses` and `feature/notes` depend **only** on `:feature:assistant:api` (`ReceiptScanner` / `NoteOrganizer`), keeping all prompts, schemas, and Gemini wiring isolated inside `:feature:assistant`.
   - `:core:ai` sits below features and never imports `app.daylo.feature.*` or `app.daylo.shared.*`.
2. **Pure UDF + 1-line ViewModels:**
   - `AssistantStore : BaseUdfStore<AssistantState, AssistantIntent, AssistantEffect>` and `AiSettingsStore : BaseUdfStore<AiSettingsState, AiSettingsIntent, AiSettingsEffect>` consume only domain `*UseCase`s and `AppClock`.
   - `AssistantViewModel` and `AiSettingsViewModel` are 1-line `UdfViewModel` wrappers registered via Koin pure DSL in `AssistantPresentationModule.kt`.
3. **Money & Numbers:** Every currency amount exchanged with Gemini or UI drafts is parsed into `Money` (`Long` piasters), never `Double` or `Float` (checked by Konsist `moneyIsNeverAFloatingPointNumber`).
4. **No Material Design:** All Assistant, Alert Pill, and AI Settings UI use `Daylo*` design system components, `Daylo.colors` / `Daylo.type`, and new vector icons in `DayloIcons` (`Sparkle`, `Alarm`, `Send`).
5. **Konsist Updates (`konsist/.../ArchitectureTest.kt`):**
   - Add `"Assistant"` and `"AiSettings"` to `prefixes` in `rulesSeeTheWholeApp`.
   - Add `"assistant"` to the checked feature list and `"notes"`, `"savings"`, `"workout"` to the `:api` module check list.
   - Add `"app.daylo.core.ai"` to the forbidden import checks in `domainCodeIsPureKotlin` and `presentationNeverImportsDataOrDatabase`.
6. **Navigation & State Restoration (`AppNavigator.kt` + `AppNavigatorTest.kt`):**
   - Add `AppKey.Assistant(val context: AssistantContext)` (supporting `Today`, `Health`, `Money`, `Library` serialization round-trip) and `AppKey.AiSettings`.
   - Keep Assistant chat state **in-memory per session** in v1 (fast, private, zero database/backup bloat).

---

## 4. Phased End-to-End Implementation Plan

### Phase 1 — Strong Medicine Alerts (Offline-Reliable) & Proactive In-App Strip
Deliver rock-solid medicine alerts that work immediately with zero network or API key.

- **Database (`core/database`) — v6 → v7:**
  - Add `@ColumnInfo(defaultValue = "0") val strongAlert: Boolean = false` to `MedicineEntity`.
  - Bump `DATABASE_VERSION = 7`, add `AutoMigration(from = 6, to = 7)`, commit generated `core/database/schemas/app.daylo.core.database.AppDatabase/7.json`.
  - Add `Migration6To7Test.kt` in `core/database/src/jvmTest/`.
  - Verify `BackupSnapshot` & `RoomBackupServiceTest` preserve `strongAlert` cleanly with default `false` on older backup files.
- **Medicine Domain & UI (`feature/medicine`):**
  - Expose `strongAlert: Boolean` on `Medicine` and `MedicineDraft` (`:domain`), map in `RoomMedicineRepository` (`:data`).
  - Add a **Strong Alert** `DayloSwitchRow` in `MedicineEditScreen` (using `DayloIcons.Alarm`) explaining that it rings like an alarm and shows over the lockscreen; display an alarm indicator on `MedicineScreen` / `MedicineDetailScreen`.
  - Add EN & AR (`values` / `values-ar`) strings (with typographic apostrophe `’` in English).
- **Platform Alert Schedulers (`core/reminders`):**
  - Add `ReminderChannel.MedicineAlert` alongside `ReminderChannel.Medicine`.
  - Update `MedicineReminderSource`: rules with `medicine.strongAlert == true` emit on `ReminderChannel.MedicineAlert`; follow-up after 15 minutes can also escalate to `MedicineAlert`.
  - Update `ReminderPlanner`: preserve `MedicineAlert` priority in iOS's 64-slot budget alongside `Medicine`.
  - **Android (`core/reminders/src/androidMain`):**
    - Add `<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />` and `<uses-permission android:name="android.permission.VIBRATE" />` in `core/reminders/src/androidMain/AndroidManifest.xml`.
    - Create dedicated high-importance alarm notification channel (`IMPORTANCE_HIGH`, `AudioAttributes.USAGE_ALARM`, alarm ringtone + vibration pattern).
    - Schedule `MedicineAlert` reminders with `AlarmManager.setAlarmClock(AlarmClockInfo(at, openIntent), fireOperation)` (falls back gracefully when exact alarm permission is revoked) so Doze never delays a critical dose.
    - Add `MedicineAlertActivity` (`showWhenLocked = true`, `turnScreenOn = true`, zero-Material native/Compose UI matching Daylo's dark/emerald aesthetic) launched as `fullScreenIntent` with large **Mark Taken**, **Snooze 10 min**, and **Skip** buttons, looping alarm sound + vibration with an automatic **60-second safety timeout** so it never drains the battery unattended.
    - Update `AndroidNotifications` so **Mark Taken / Skip** from notification action or in-app action dismisses the notification and signals `MedicineAlertActivity` to stop ringing immediately.
  - **iOS (`core/reminders/src/iosMain`):**
    - Set `content.setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)` for `ReminderChannel.MedicineAlert` (supported on `IPHONEOS_DEPLOYMENT_TARGET = 16.0`) and add `MedicineAlert` notification sound handling.
- **Proactive In-App Due Alert Strip (`shared` + `feature/medicine/api`):**
  - Extend `MedicineToday` (`:feature:medicine:api`) with `strongAlert` on `PlannedDose` / `observeDueNow(...)` so `AppShell.kt` can surface a calm, dismissible **Due Medicine Alert Banner** above `GlassTabBar` whenever a dose is `Due` across any tab — 1 tap for **Taken** or **Dismiss**, 100% local, zero API calls.
- **Phase 1 Gate:** `./gradlew jvmTest :konsist:test :androidApp:assembleDebug :androidApp:assembleRelease`.

---

### Phase 2 — `:core:ai` Foundation & `Settings → AI Assistant`
Build the standalone Gemini transport, secure key storage, and Settings control center.

- **New Gradle Module (`core/ai`):**
  - Add `:core:ai` in `settings.gradle.kts` (`daylo.kmp.library` + `kotlin.serialization`).
  - Domain-neutral contracts in `commonMain`:
    - `AiModel` (`Hydrogen("gemini-4-hydrogen")`, `Lite("gemini-3.5-flash-lite")`), `AiScope` enum (8 Daylo areas), `AiConfig`, `AiMessage`, `AiContentPart` (`Text`, `JpegImage`), `AiToolDeclaration`, `AiToolCall`, `AiResponse` (`Text`, `ToolCalls`), `AiError`.
    - `AiClient` interface (`generate(...)`, `testConnection(...)`) and `AiConfigRepository` (`config: Flow<AiConfig>`, `saveApiKey(...)`, `clearApiKey()`, `setEnabled(...)`, `setModel(...)`, `setScopeEnabled(...)`).
  - `GeminiAiClient`: serializes requests to `POST https://generativelanguage.googleapis.com/v1/interactions` (`x-goog-api-key`, `Api-Revision: 2026-05-20`, `store = false`, `thinking_level` per model, optional `response_format` JSON schema, optional `tools`), parses `steps` (`thought`, `function_call`, `model_output`), maps HTTP errors (`401`/`403` → `InvalidApiKey`, `429` → `RateLimited`, safety blocks, timeouts).
  - `AiHttpTransport` (`expect`/`actual`):
    - `androidMain` & `jvmMain`: `HttpURLConnection` on `Dispatchers.IO` with explicit connect/read timeouts (`15s` / `45s`).
    - `iosMain`: `NSURLSession.sharedSession.dataTaskWithRequest` bridged to `suspendCancellableCoroutine`.
  - `AiKeyStorage` (`expect`/`actual`):
    - `androidMain`: Android Keystore `AES/GCM/NoPadding` encrypted key in `daylo_ai_secure` prefs.
    - `iosMain`: Security framework Keychain (`SecItemAdd` / `SecItemCopyMatching` / `SecItemDelete`).
    - `jvmMain`: in-memory store for tests.
  - `DataStoreAiConfigRepository`: stores `device_ai_enabled`, `device_ai_model`, `device_ai_scopes` in DataStore + key via `AiKeyStorage`.
  - `aiModule` + `platformAiModule` registered in `shared/.../di/AppKoin.kt`.
- **Android Manifest (`androidApp/src/main/AndroidManifest.xml`):**
  - Add `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE`.
- **Settings Integration (`feature/assistant` Settings or `AiSettings` screen):**
  - Add a row in `SettingsScreen.kt` (**AI Assistant**) opening `AppKey.AiSettings` (`AiSettingsStore`, 1-line `AiSettingsViewModel`, `AiSettingsScreen`).
  - Controls: Master Enable switch, Masked API key field with paste/clear & Google AI Studio setup hint, Model selector (`Gemini 4 Hydrogen` vs `Gemini 3.5 Flash-Lite`), Per-Area Privacy Scope switches (`AiScope`), Free-Tier privacy disclosure note, and **"Test Connection"** button calling `AiClient.testConnection()`.
- **Phase 2 Gate:** `GeminiAiClientTest` (mock transport covering valid JSON, structured schema, tool call response, `401`, `429`, offline), `AiSettingsStoreTest`, `KoinGraphTest`, `:konsist:test`, `:androidApp:assembleRelease`.

---

### Phase 3 — Global Context-Aware Assistant, Quick Capture & Multimodal Scanning
Bring the Assistant into every tab while keeping writes safe via Preview & Confirm cards.

- **New Feature Modules (`settings.gradle.kts`):**
  - `:feature:assistant:api`
  - `:feature:assistant:domain`
  - `:feature:assistant:data`
  - `:feature:assistant:presentation`
- **Global Entry Point ("All Over the App"):**
  - Add `DayloIcons.Sparkle` trailing icon button in `DayloScreenHeader` on all 4 root screens:
    - `TodayScreen` (with `TodayContext`: opens `AppKey.Assistant(AssistantContext.Today)`)
    - `HealthHub` (`AssistantContext.Health` — knows whether Medicine, Water, or Workout is active)
    - `MoneyHub` (`AssistantContext.Money` — knows whether Expenses, Bills, or Savings is active)
    - `LibraryHub` (`AssistantContext.Library` — knows whether Reading or Notes is active)
  - `AssistantScreen` opens with contextual starter chips matching the origin tab/segment, text input + attachment picker (camera/gallery JPEG compressed via existing resize logic), and clean `DayloCard` message bubbles in English/Arabic RTL.
- **Natural-Language Quick Capture (Structured Output + Preview & Confirm):**
  - `AssistantGateway` parses user text (or camera photo) into a typed `ProposedAction` sealed hierarchy using Gemini `response_format` JSON Schema (`store = false`):
    1. **`CreateMedicine`**: extracts `name`, `dose`, `times` (local 24h), `days`, `durationDays` (`endDate`), `stock`, `perDose`, `refillAt`, and **`strongAlert`** (e.g., *"أضف أوجمنتين 1 جم كل 12 ساعة الساعة 9 صباحاً ومساءً لمدة 7 أيام وخليه تنبيه قوي"*).
    2. **`LogExpense`**: extracts `amountPiasters` (`Long`), `categoryId` (matched against user's actual categories), `note`, `date` (not in future).
    3. **`MarkDoseTaken` / `MarkDoseSkipped`**: matches medicine + closest open dose today.
    4. **`AddWater`**: extracts `amountMl`.
    5. **`MarkBillPaid`**: matches active unpaid bill.
    6. **`AddReadingPages`**: updates active reading book progress (clamped cleanly by `ReadingRules`).
    7. **`CreateNote`**: extracts `title`, `body`, `tags`, `isLink`.
  - Every `ProposedAction` displays an interactive **Preview & Confirm card** inside the Assistant feed (user can **Confirm**, **Edit in Screen** — navigating straight to e.g. `MedicineEdit` or `ExpenseEdit` — or **Cancel**). Writes go strictly through thin `:api` / repository interfaces.
- **Smart Receipt & Medicine Photo Scanning (`:feature:assistant:api`):**
  - Expose `ReceiptScanner` and `MedicineExtractor` interfaces from `:feature:assistant:api` (implemented in `:feature:assistant:data`).
  - **`ExpenseEditScreen` integration:** When a receipt photo is attached, show a **"Scan with AI"** `DayloPillButton` (hidden/disabled cleanly if AI isn't enabled, or shows a prompt linking to AI Settings) → runs `ReceiptScanner` → pre-fills `amount`, `date`, `note`, and `category` with a one-tap review toast.
  - **Assistant Camera/Gallery attachment:** User attaches a **medicine box / prescription photo** or **receipt photo** in Assistant → AI proposes `CreateMedicine` or `LogExpense` Confirm Card (with clear medical disclaimer that schedule extraction must be verified by the user against their doctor's instructions).
- **Phase 3 Gate:** `AssistantStoreTest` (Turbine: quick-capture confirm writes via fakes, cancel mutates nothing, `429` offers switch to Lite), `ReceiptScannerTest`, `MedicineExtractorTest`, `ExpenseEditStoreTest`, `AppNavigatorTest`, `KoinGraphTest`, `:konsist:test`, `:androidApp:assembleRelease`.

---

### Phase 4 — "Ask My Daylo" Local Tool-Calling, Notes Helper & Polish
Enable cross-app answers from your real on-device data (under per-area privacy toggles) plus note intelligence.

- **Thin Feature `:api` Expansion:**
  - Extend existing `:api` modules with read-only summary/action methods needed by Assistant tools:
    - `feature/medicine/api`: add `strongAlert` awareness, adherence summary for date range, list active medicines, log dose, create medicine.
    - `feature/expenses/api`: category breakdown for month/range, list categories, save expense.
    - `feature/bills/api`: list active bills & monthly average, mark paid.
    - `feature/water/api`: 7-day / N-day water summary.
    - `feature/reading/api`: current books & yearly finished count, add pages.
  - Add 3 new minimal `:api` modules (pure Kotlin data classes + interfaces only, respecting `featureApiModulesStayThin` in Konsist):
    - `feature/notes/api`: `searchNotes(query, tag)`, `listTags()`, `saveNote(...)` (reusing `NoteSearch` Arabic `"ال"` stripping).
    - `feature/savings/api`: `observeGoalsSummary()` (target, saved, monthly required pace).
    - `feature/workout/api`: `recentWorkouts(limit)`, `exerciseProgress(exerciseName)` (weights in grams → formatted kg).
- **Local Tool-Calling Loop (`GeminiAssistantGateway` + `LocalToolExecutor`):**
  - Declare up to 7 read tools filtered dynamically by `AiConfig.allowedScopes` (disabled scopes are neither declared to Gemini nor executed locally):
    1. `get_today_overview`
    2. `get_medicine_adherence`
    3. `get_spending_summary`
    4. `get_upcoming_bills`
    5. `get_savings_progress`
    6. `search_notes`
    7. `get_workout_progress`
  - Stateless multi-turn tool loop (max 4 hops): on `function_call`, execute local Daylo `:api` query, append exact model steps + `function_result`, and request final answer (switching gracefully to Lite or partial response on timeout/`429`).
- **Notes Auto-Organizer (`NoteOrganizer` in `:feature:assistant:api`):**
  - Add **"Suggest tags & summary"** button in `NoteEditScreen` → inspects note title/body/link URL + user's existing tag list → proposes concise title (if empty), summary/takeaways, and up to 8 normalized tags preferring existing tags.
- **Polish & Documentation Sync:**
  - Full bilingual audit across all new `values/strings.xml` and `values-ar/strings.xml` (including full 6-form Arabic `<plurals>` where needed, RTL alignment, Arabic digits via `DayloFormat`, separators in code not XML).
  - Update [ARCHITECTURE.md](ARCHITECTURE.md), [FEATURES.md](FEATURES.md), and [DECISIONS.md](DECISIONS.md).
- **Phase 4 Gate:** Tool-calling integration tests (enforcing `AiScope` filtering, 4-hop cap, Arabic FTS note lookup), `NoteEditStoreTest`, full verification suite.

---

## 5. Verification, R8 Release & Security Checklist

Run after every phase before committing:

```bash
# Unit tests (JVM + Room in-memory + Store Turbine tests) & Konsist Clean Architecture guardrails
./gradlew jvmTest :konsist:test

# Android debug build
./gradlew :androidApp:assembleDebug

# Android release build (R8 strict mode enabled — verify no reflective constructor stripping)
./gradlew :androidApp:assembleRelease

# iOS framework link check (verifies all expect/actual & NSURLSession/Keychain bindings compile)
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
```

### Mandatory Pre-Commit Checks
1. **Zero live network calls in tests:** All `:core:ai` and `:feature:assistant` tests use fake `AiHttpTransport` / fake `AiClient` implementations.
2. **Release APK DEX audit:** Whenever new `@Serializable` models, `Activity` declarations (`MedicineAlertActivity`), or Koin modules are added, inspect `androidApp/build/outputs/apk/release/androidApp-release-unsigned.apk` with `dexdump` if any reflection/serialization edge case changes.
3. **Public repo hygiene:** Never commit API keys, `local.properties`, `daylo.jks`, or `androidApp/release/`; never add AI tools as commit co-authors ([AGENTS.md](../AGENTS.md)).
