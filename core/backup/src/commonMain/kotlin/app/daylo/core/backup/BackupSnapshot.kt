package app.daylo.core.backup

import app.daylo.core.database.bill.BillEntity
import app.daylo.core.database.book.BookEntity
import app.daylo.core.database.category.CategoryEntity
import app.daylo.core.database.expense.CapturedTransactionEntity
import app.daylo.core.database.expense.ExpenseEntity
import app.daylo.core.database.medicine.DoseLogEntity
import app.daylo.core.database.medicine.MedicineEntity
import app.daylo.core.database.medicine.MedicineScheduleEntity
import app.daylo.core.database.note.NoteEntity
import app.daylo.core.database.note.NoteTagEntity
import app.daylo.core.database.note.TagEntity
import app.daylo.core.database.prayer.PrayerLogEntity
import app.daylo.core.database.rituals.DailyTaskEntity
import app.daylo.core.database.rituals.FocusSessionEntity
import app.daylo.core.database.rituals.HabitEntity
import app.daylo.core.database.rituals.HabitLogEntity
import app.daylo.core.database.savings.SavingsEntryEntity
import app.daylo.core.database.savings.SavingsGoalEntity
import app.daylo.core.database.water.WaterEntryEntity
import app.daylo.core.database.workout.ExerciseEntity
import app.daylo.core.database.workout.WorkoutEntity
import app.daylo.core.database.workout.WorkoutSetEntity
import app.daylo.core.database.workout.WorkoutTemplateEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Everything in Daylo at one moment: every table row and every setting.
 * New tables get a default (an empty list), so files from older versions still load.
 */
@Serializable
internal data class BackupSnapshot(
    /** The database version that wrote this file. A newer one than the app's is refused. */
    val databaseVersion: Int,
    val createdAtMillis: Long,
    val categories: List<CategoryEntity> = emptyList(),
    val medicines: List<MedicineEntity> = emptyList(),
    val medicineSchedules: List<MedicineScheduleEntity> = emptyList(),
    val doseLogs: List<DoseLogEntity> = emptyList(),
    val waterEntries: List<WaterEntryEntity> = emptyList(),
    val bills: List<BillEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val savingsEntries: List<SavingsEntryEntity> = emptyList(),
    val books: List<BookEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val noteTags: List<NoteTagEntity> = emptyList(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val workouts: List<WorkoutEntity> = emptyList(),
    val workoutSets: List<WorkoutSetEntity> = emptyList(),
    val workoutTemplates: List<WorkoutTemplateEntity> = emptyList(),
    val prayerLogs: List<PrayerLogEntity> = emptyList(),
    val capturedTransactions: List<CapturedTransactionEntity> = emptyList(),
    val dailyTasks: List<DailyTaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val settings: List<StoredSetting> = emptyList(),
) {
    /** How many things the file holds, shown after a restore. Settings are not counted. */
    val itemCount: Int
        get() = categories.size + medicines.size + medicineSchedules.size + doseLogs.size + waterEntries.size +
            bills.size + expenses.size + capturedTransactions.size + savingsGoals.size + savingsEntries.size +
            books.size + notes.size + exercises.size + workouts.size + workoutTemplates.size +
            prayerLogs.size + dailyTasks.size + habits.size + focusSessions.size

    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}

/** One saved setting. Its [type] says how to read [value] back. */
@Serializable
internal data class StoredSetting(
    val key: String,
    val type: SettingType,
    val value: String = "",
    val values: List<String> = emptyList(),
)

internal enum class SettingType { Text, Int, Long, Boolean, Float, Double, TextSet }
