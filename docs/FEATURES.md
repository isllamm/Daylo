# Daylo features

What each part of the app does, the rules behind it, and where its code is.
Paths are short: `feature/medicine/impl` means `feature/medicine/impl/src/commonMain/kotlin/app/daylo/feature/medicine/impl/`.

| Tab | Parts |
|---|---|
| Today | Today's doses, next prayer, water, bills due, month spending, the book you are reading. Settings opens from here |
| Prayer | Offline prayer times, countdown, prayed log, and silent-bypass Takbeer alarms |
| Health | Medicine, Water, Workout |
| Money | Expenses, Bills, Savings |
| Library | Reading, Notes and links |

---

## Today (`feature/today`)

One screen with tiles for the day. It only reads other features through their `api` modules.

- **Prayer:** next prayer countdown and quick mark-prayed toggle; opens the Prayer tab.
- **Medicine:** today's doses with their state; tap to mark taken. Refill warnings.
- **Water:** today's total against the goal; quick add.
- **Bills:** unpaid bills due in the next few days (overdue first), with Mark paid.
- **Expenses:** what you spent this month.
- **Reading:** the book you are reading, with "+10 pages".
- Opens Settings and jumps to the right tab and segment for each tile.

Files: `TodayContract.kt`, `TodayViewModel.kt`, `TodayScreen.kt`. Tests: `TodayViewModelTest`.

---

## Prayer Times (`feature/prayer`)

- Dedicated 5th tab (`Tab.Prayer`) with offline 2-pass astronomical calculation (`Fajr`, `Sunrise`, `Dhuhr`, `Asr`, `Maghrib`, `Isha`) supporting Egyptian Survey (default) and standard calculation methods, Shafi/Hanafi Asr madhhab, Egypt governorates and Arab/world city presets, and per-prayer minute offsets.
- Live hero countdown to the next prayer, day stepper, prayed status toggles persisted in Room (`prayer_log`), and per-prayer alert mode cycling (`Off`, `Notification`, `Takbeer Alarm`).
- **Silent-bypass Takbeer alarm:** On Android, `PrayerAlarmService` plays bundled `prayer_takbeer.ogg` over `AudioAttributes.USAGE_ALARM` (`STREAM_ALARM`) so it rings aloud even when the phone ringer is Silent or Vibrate (with an in-app alarm-volume warning and one-tap **Test Takbeer** button). On iOS, `IosReminderScheduler` delivers `TimeSensitive` notifications with bundled `prayer_takbeer.caf` (system limitation: standard apps cannot bypass the hardware mute switch without Apple's Critical Alerts entitlement).

---

## Home-screen widget (Android, `shared/.../widget`)

- **Daylo today** (about 4 × 2 cells, resizable): the next open dose with its time, next prayer time, water today against the goal
  with a bar, and how many bills are due this week (overdue included). Tap it to open Daylo.
- Built with Glance. It follows the phone's light or dark mode and is written in the app's language.
- It updates when doses, water or bills change (while the app process runs), at midnight, and every 30 minutes.
- With App lock on it shows only "Daylo is locked", because anyone can see the home screen.
- No iOS widget yet (WidgetKit needs an App Group on your Apple account).

Files: `shared/src/commonMain/.../widget/TodaySummary.kt` (`TodaySummary`, `TodaySummarySource`, `TodayWidgetTexts`),
`shared/src/androidMain/.../widget/TodayWidget.kt`, `shared/src/androidMain/res/xml/today_widget_info.xml`,
`shared/src/androidMain/AndroidManifest.xml`. Tests: `TodaySummaryTest`.

---

## Medicine (`feature/medicine/api`, `feature/medicine/impl`)

- A medicine has a name, a dose text (your own words, like "1 pill"), reminder times, days of the week,
  a start date and an optional end date.
- Optional stock: how many you have, how much one dose uses, and a refill level.
  Taking a dose lowers the stock; at the refill level you get one "Refill soon" notification and a label in the app.
- Each dose is **Taken, Skipped, Missed, Due or Upcoming** (`DoseCalendar`, pure and tested).
- Week grid of the last days on the medicine detail screen. The week starts on Sunday.
- Reminders: loud channel, buttons Taken / Snooze (10 min) / Skip, one follow-up 15 minutes later if nothing was done.
- **Strong alert:** opt-in alarm mode per medicine (full-screen lockscreen alarm on Android, Time-Sensitive alert on iOS), plus an offline in-app due-dose banner above the tab bar.

Screens: list (`MedicineScreen`), detail (`MedicineDetailScreen`), add/edit (`MedicineEditScreen`).
Domain: `domain/Medicine.kt`, `domain/UseCases.kt` (`AnswerDose`, `SaveMedicine`, `DeleteMedicine`, `AddStock`).
Reminders: `reminders/MedicineReminders.kt`. Tables: `medicine`, `medicine_schedule`, `dose_log`.

---

## Water (`feature/water/api`, `feature/water/impl`)

- Add water with quick buttons (glass 250 ml, bottle 500 ml) or your own amount. Undo is a delete.
- Daily goal: 2.5 litres by default, 500–6000 ml in steps of 250.
- Optional reminders every 60, 90, 120 or 180 minutes between two times (off until you turn them on).
- The water settings screen opens from the Water segment.

Domain: `domain/Water.kt`. Data: `data/WaterData.kt`. Reminders: `reminders/WaterReminderSource.kt`. Table: `water_entry`.

---

## Workout (`feature/workout`)

Done when: logging a repeated set takes two taps.

- **Exercises** have a name (unique, ignoring case) and a type: **weight** (reps × kg), **reps**, or **time** (seconds).
  The type is locked once the exercise has sets.
- **Start workout** opens the logger. Only one workout is open at a time; Start goes back to it.
  A workout left open more than 6 hours is closed when you tap Start (deleted if it has no sets).
- **Logger:** pick an exercise (the last one you did is picked for you), then:
  - the button says **Repeat last set** when the numbers match your last set of that exercise, else **Log set**;
  - so a repeated set is two taps: the exercise, then Repeat;
  - steppers for reps and seconds; weight has a text box (Latin or Arabic digits, `.` `,` or `٫`) and −/+ 2.5 kg.
- **Rest timer** starts after each set: 90 s by default, −15 / +15 / Skip, range 15–600 s, remembered in settings.
  A vibration when it ends (only while the screen is open; there is no notification).
- **Finish** asks to confirm. A workout with no sets is dropped. The end time is now, or 5 minutes after the
  last set if you tap Finish much later.
- **First time:** 8 one-tap suggestions (bench press, squat, deadlift, overhead press, row, pull-up, push-up, plank)
  in the app language.
- **History:** the last 20 finished workouts, named by their exercises. Detail screen with all sets; delete a workout.
- **Progress chart:** best set per week for one exercise, last 8 weeks (week starts Sunday).
  Weight exercises compare by weight, then reps.
- Weights are stored in grams (no rounding errors).

Files: `domain/Workout.kt` (`WorkoutRules`, `Progress`, `StartWorkout`, `LogSet`, `FinishWorkout`, `SaveExercise`),
`data/RoomWorkoutRepository.kt`, `presentation/Workout*`, `presentation/ExerciseEdit*`, `presentation/WorkoutUi.kt`.
Tables: `exercise`, `workout`, `workout_set`. Tests: `WorkoutDomainTest`, `WorkoutLogViewModelTest`, `WorkoutDaoTest`.

---

## Expenses (`feature/expenses/api`, `feature/expenses/impl`)

- An expense has an amount (EGP), a category, a note, a date (not in the future) and an optional **receipt photo**.
- Built-in categories (Food, Transport, Home, Fun, Bills, Health) plus your own with a color.
  A new expense starts in the category you used last.
- Month view: total, a bar per day, a breakdown by category, and the list grouped by day.
- Paying a bill writes an expense in the Bills category (through `ExpenseRecorder`).
- **Receipt photos:** take a photo or choose one. It is made smaller (max 1600 px, JPEG) and kept in the app's
  own folder (`receipts/`); only the file name is in the database. A new photo is written only when you save.
  Replacing or removing a photo, or deleting the expense, deletes the file. Photos are **not** in the backup;
  after a restore on another phone the expense says "The photo is not on this phone".
- **Scan with AI (optional):** when Gemini is enabled, a **Scan with AI** button fills amount, date, note, and category from the attached receipt photo for review.

Files: `domain/Expenses.kt` (`SaveExpense`, `AddCategory`, `MonthMath`, `ReceiptPhotos`),
`data/RoomExpenseRepository.kt`, `data/FileKitReceiptPhotos.kt` (+ `Camera.android.kt` / `Camera.ios.kt`),
`presentation/Expense*`. Tables: `expense`, `category`. Tests: `SaveExpenseTest`, `MonthMathTest`, `ReceiptPhotoTest`.

---

## Bills (`feature/bills/api`, `feature/bills/impl`)

- Bills and subscriptions, each with an amount and a cycle: weekly, monthly, yearly, or every N days.
- A monthly bill set up on the 31st is due on the last day of shorter months.
- Reminder on the day or N days before; new bills default to 1 day before at 9:00 AM.
- **Mark paid** (here or on Today): writes the expense and moves the bill to its next due date, in one transaction.
- The list shows active bills by next due date and a monthly average across cycles.

Files: `domain/Bills.kt` (`BillDates`, `SaveBill`, `MarkBillPaid`), `data/RoomBillRepository.kt`,
`presentation/Bill*`, `reminders/BillReminderSource.kt`. Table: `bill`.

---

## Savings (`feature/savings`)

- Goals with a target amount and an optional date.
- Put money in or take it out (you can't take out more than is saved), with a quick "+ 500" button.
- With a date, it tells you how much to put in each month to make it.
- History of moves per goal. Deleting a goal deletes its history.

Files: `domain/Savings.kt` (`SavingsMath`, `SaveGoal`, `MoveMoney`), `data/RoomSavingsRepository.kt`,
`presentation/Savings*`. Tables: `savings_goal`, `savings_entry`.

---

## Reading (`feature/reading/api`, `feature/reading/impl`)

- Books with a status: **Want to read, Reading, Finished**. Pages are optional.
- "+10 pages" on the book and on Today; never past the last page. At the last page the next step is Finished.
- Starting sets the start date, finishing sets the finish date; finished books can get 1–5 stars.
- Count of books finished this year.

Files: `domain/Reading.kt` (`ReadingRules`, `SaveBook`, `ReadPages`, `FinishBook`), `data/RoomBookRepository.kt`,
`presentation/Reading*`, `presentation/BookEdit*`. Table: `book`.

---

## Notes and links (`feature/notes`)

- Two kinds: **note** (title + text) and **link** (a web address, shown by its site name).
- Tags: typed as "kmp, home #food" (commas, spaces and # split them); up to 8 per note, 24 letters each.
- Pin notes to the top. Filter by tag.
- **Search** uses SQLite full-text search: every typed word must start a word in the note. Arabic works the way
  people type: "الفرامل" also finds "والفرامل" (the article is stripped when storing and when searching).
- Links found in text keep a closing bracket only when the address opened it (`wiki/Kotlin_(language)`).
- **Share to Daylo** (Android): text shared from another app is saved as a note, or as a link if it is a web
  address; a link you already saved is opened instead of saved twice.
- **Suggest tags & summary (optional):** when Gemini is enabled, NoteEdit offers AI tag/title/summary suggestions matching existing tags.

Files: `domain/Notes.kt` (`Links`, `Tags`, `NoteSearch`), `data/RoomNoteRepository.kt`, `presentation/Note*`,
`presentation/ShareViewModel.kt`. Tables: `note`, `note_fts` (FTS4 search index), `tag`, `note_tag`. Tests: `NotesDomainTest`,
`NotesViewModelTest`, `NoteSearchIndexTest`.

---

## Settings (`feature/settings`)

- Language: System / English / العربية. Theme: System / Light / Dark.
- **Privacy → App lock:** fingerprint, face or screen lock when Daylo opens (see ARCHITECTURE.md, App lock).
  Needs a screen lock on the phone, and Android 10 or newer.
- Reminders: notification permission, battery saving (Android), send a test reminder.
- Assistant → **AI Assistant (Gemini):** opt-in master switch, encrypted Google AI Studio API key, Test Connection, model choice (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`), and per-area privacy toggles (`AiScope`).
- Data → **Backup:** make an encrypted backup file, restore one, monthly backup reminder.
- Debug builds: the design system gallery.

Files: `SettingsContract.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt`, `ai/AiSettings*`, `backup/Backup*`.

---

## AI Assistant (`core/ai`, `feature/assistant`)

- Opened from any of the four root tabs (**Today**, **Health**, **Money**, **Library**) with context-aware starter prompts.
- **Quick Capture with Preview & Confirm cards:** natural-language text or attached box/receipt photos propose typed actions (medicine with duration & strong alert, expense, dose, water, bill paid, reading pages, note) that are saved only after tapping Confirm.
- **Ask My Daylo (local tool-calling):** answers questions about spending breakdown, medicine adherence, water intake, upcoming bills, savings pace, workout history/weights, and notes via read-only tools filtered by per-area `AiScope` settings.

---

## Shared across features

- **Reminders:** `core/reminders` (see ARCHITECTURE.md).
- **Backup:** `core/backup`. Everything except receipt photos and `device_` settings.
- **App lock:** `core/lock` + `shared/lock/LockCover.kt`.
- **Tablet layout:** screens up to 720 dp wide, centered (`shared/AppShell.kt`).
