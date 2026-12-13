# Decisions already made

Product and technical choices. Keep them unless the owner asks to change one.
"Owner" means the person who uses and builds Daylo. Items marked *(set during the build, to review)* were chosen
while building phases 4–6 and still need the owner's look.

## Whole app

- Just for one person. Android and iOS. Local-first by default: no account, no analytics, no ads. Optional BYOK Gemini API (`INTERNET` permission) connects only when the owner enables AI and pastes their own Google AI Studio key in Settings; the key and AI preferences stay device-only (`device_ai_*`) and are excluded from backups.
- English and Arabic. Arabic is right-to-left with Arabic digits. Font: Readex Pro for both.
- Money is EGP only. Units: kg for workouts, ml for water. No unit setting.
- The week starts on Sunday everywhere.
- Own design system, bold style, no Material. The bottom tab bar is "liquid glass".
- Clean architecture with compile-time Gradle layer modules per feature (`:domain`, `:data`, `:presentation`, plus `:api`), pure-Kotlin UDF (`BaseUdfStore`) decoupled from thin `UdfViewModel`, Koin (pure DSL) for DI, Room 3 for data, and unused logging dependency (`kermit`) removed.

## Medicine and water (phase 2)

- One follow-up reminder 15 minutes after a dose if nothing was done. Snooze is 10 minutes.
- Refill: a "Refill soon" label plus one notification when stock reaches the refill level.
- Water reminders are off until turned on.

## Money and backup (phase 3)

- The backup passphrase is typed each time (export and restore). It is never stored.
- New bills remind 1 day before at 9:00 AM (editable per bill).
- Charts are Daylo's own code (no chart library).

## Library (phase 4) *(set during the build, to review)*

- Notes and links are one list with two kinds; tags instead of folders.
- Text shared to Daylo becomes a note (or a link) and opens so you can add tags. Android only for now.
- Search uses SQLite full-text search; Arabic searches ignore the "ال" article.

## Workout (phase 5) *(set during the build, to review)*

- No exercises at first; 8 one-tap suggestions instead.
- Three exercise types: weight, reps, time. The type is locked once there are sets.
- Weights in grams, 2.5 kg steps, a typed weight box that reads any digits.
- Rest timer in the app only (no notification): 90 s default, ±15 s, 15–600 s, saved in settings.
- Vibration when a set is logged and when the rest ends.
- "Repeat last set" when the numbers match the last set: two taps for a repeated set.
- Finishing asks first; empty workouts are dropped; a workout open more than 6 hours is closed on the next Start.
- Workouts have no names; history titles come from exercise names. History shows the last 20.
- Chart: best set per week, last 8 weeks.
- No Today tile for workouts.

## Polish (phase 6) *(set during the build, to review)*

- **App lock** uses the phone's own prompt (no extra library). Locks at start and after 30 seconds away.
  Per phone, not in backups. Android 10+ (older phones see "not supported"). Screenshots stay allowed;
  only the recent-apps preview is hidden (Android 13+, and iOS).
- **Receipt photos** on expenses: camera or photo picker, made small (1600 px JPEG), kept on the phone.
  They are **not** in the backup file, because a file with many photos would need too much memory to make.
  Putting them in the backup needs a new backup format; ask the owner first.
- **Tablet layout:** screens up to 720 dp wide, centered. No two-pane layout yet. iOS stays iPhone-only
  (it runs scaled on iPad); turning on iPad is a project setting to decide with the owner.
- **Performance:** R8 code and resource shrinking on for Android release builds (APK about 7 MB instead of about 20 MB).
- **Android widget** (owner chose it, Glance 1.2.0 approved): one "Daylo today" widget with the next dose,
  water and bills due. It hides everything when App lock is on.
- **Waiting for the owner** (they need new libraries or the owner's Apple account):
  the iOS widget (WidgetKit with an App Group), Coil for images, baseline profiles, the iOS share extension.

## Working rules

- Don't boot the Android emulator unless asked: it is too heavy for the owner's machine.
- Ask before adding a library.
- Never add AI tools as co-authors in commits.
- The repo is public: no secrets, `local.properties` stays out of git.
