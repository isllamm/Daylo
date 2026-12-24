package app.daylo.core.database.backup

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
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

/**
 * Reads and replaces every table for the backup file. Call the replace functions inside one write transaction:
 * clear children before parents, insert parents before children.
 */
@Dao
interface BackupDao {
    @Query("SELECT * FROM category ORDER BY id") suspend fun categories(): List<CategoryEntity>
    @Query("SELECT * FROM medicine ORDER BY id") suspend fun medicines(): List<MedicineEntity>
    @Query("SELECT * FROM medicine_schedule ORDER BY id") suspend fun medicineSchedules(): List<MedicineScheduleEntity>
    @Query("SELECT * FROM dose_log ORDER BY id") suspend fun doseLogs(): List<DoseLogEntity>
    @Query("SELECT * FROM water_entry ORDER BY id") suspend fun waterEntries(): List<WaterEntryEntity>
    @Query("SELECT * FROM bill ORDER BY id") suspend fun bills(): List<BillEntity>
    @Query("SELECT * FROM expense ORDER BY id") suspend fun expenses(): List<ExpenseEntity>
    @Query("SELECT * FROM captured_tx ORDER BY id") suspend fun capturedTransactions(): List<CapturedTransactionEntity>
    @Query("SELECT * FROM savings_goal ORDER BY id") suspend fun savingsGoals(): List<SavingsGoalEntity>
    @Query("SELECT * FROM savings_entry ORDER BY id") suspend fun savingsEntries(): List<SavingsEntryEntity>
    @Query("SELECT * FROM book ORDER BY id") suspend fun books(): List<BookEntity>
    @Query("SELECT * FROM note ORDER BY id") suspend fun notes(): List<NoteEntity>
    @Query("SELECT * FROM tag ORDER BY id") suspend fun tags(): List<TagEntity>
    @Query("SELECT * FROM note_tag ORDER BY noteId, position") suspend fun noteTags(): List<NoteTagEntity>
    @Query("SELECT * FROM exercise ORDER BY id") suspend fun exercises(): List<ExerciseEntity>
    @Query("SELECT * FROM workout ORDER BY id") suspend fun workouts(): List<WorkoutEntity>
    @Query("SELECT * FROM workout_set ORDER BY id") suspend fun workoutSets(): List<WorkoutSetEntity>
    @Query("SELECT * FROM workout_template ORDER BY id") suspend fun workoutTemplates(): List<WorkoutTemplateEntity>
    @Query("SELECT * FROM prayer_log ORDER BY id") suspend fun prayerLogs(): List<PrayerLogEntity>
    @Query("SELECT * FROM daily_task ORDER BY id") suspend fun dailyTasks(): List<DailyTaskEntity>
    @Query("SELECT * FROM habit ORDER BY id") suspend fun habits(): List<HabitEntity>
    @Query("SELECT * FROM habit_log ORDER BY id") suspend fun habitLogs(): List<HabitLogEntity>
    @Query("SELECT * FROM focus_session ORDER BY id") suspend fun focusSessions(): List<FocusSessionEntity>

    @Query("DELETE FROM dose_log") suspend fun clearDoseLogs()
    @Query("DELETE FROM medicine_schedule") suspend fun clearMedicineSchedules()
    @Query("DELETE FROM medicine") suspend fun clearMedicines()
    @Query("DELETE FROM water_entry") suspend fun clearWaterEntries()
    @Query("DELETE FROM captured_tx") suspend fun clearCapturedTransactions()
    @Query("DELETE FROM expense") suspend fun clearExpenses()
    @Query("DELETE FROM bill") suspend fun clearBills()
    @Query("DELETE FROM savings_entry") suspend fun clearSavingsEntries()
    @Query("DELETE FROM savings_goal") suspend fun clearSavingsGoals()
    @Query("DELETE FROM category") suspend fun clearCategories()
    @Query("DELETE FROM reminder_snooze") suspend fun clearSnoozes()
    @Query("DELETE FROM book") suspend fun clearBooks()
    @Query("DELETE FROM note_tag") suspend fun clearNoteTags()
    @Query("DELETE FROM note") suspend fun clearNotes()
    @Query("DELETE FROM tag") suspend fun clearTags()
    @Query("DELETE FROM workout_set") suspend fun clearWorkoutSets()
    @Query("DELETE FROM workout") suspend fun clearWorkouts()
    @Query("DELETE FROM workout_template") suspend fun clearWorkoutTemplates()
    @Query("DELETE FROM exercise") suspend fun clearExercises()
    @Query("DELETE FROM prayer_log") suspend fun clearPrayerLogs()
    @Query("DELETE FROM habit_log") suspend fun clearHabitLogs()
    @Query("DELETE FROM habit") suspend fun clearHabits()
    @Query("DELETE FROM daily_task") suspend fun clearDailyTasks()
    @Query("DELETE FROM focus_session") suspend fun clearFocusSessions()

    @Insert suspend fun insertCategories(rows: List<CategoryEntity>)
    @Insert suspend fun insertMedicines(rows: List<MedicineEntity>)
    @Insert suspend fun insertMedicineSchedules(rows: List<MedicineScheduleEntity>)
    @Insert suspend fun insertDoseLogs(rows: List<DoseLogEntity>)
    @Insert suspend fun insertWaterEntries(rows: List<WaterEntryEntity>)
    @Insert suspend fun insertBills(rows: List<BillEntity>)
    @Insert suspend fun insertExpenses(rows: List<ExpenseEntity>)
    @Insert suspend fun insertCapturedTransactions(rows: List<CapturedTransactionEntity>)
    @Insert suspend fun insertSavingsGoals(rows: List<SavingsGoalEntity>)
    @Insert suspend fun insertSavingsEntries(rows: List<SavingsEntryEntity>)
    @Insert suspend fun insertBooks(rows: List<BookEntity>)
    @Insert suspend fun insertNotes(rows: List<NoteEntity>)
    @Insert suspend fun insertTags(rows: List<TagEntity>)
    @Insert suspend fun insertNoteTags(rows: List<NoteTagEntity>)
    @Insert suspend fun insertExercises(rows: List<ExerciseEntity>)
    @Insert suspend fun insertWorkouts(rows: List<WorkoutEntity>)
    @Insert suspend fun insertWorkoutSets(rows: List<WorkoutSetEntity>)
    @Insert suspend fun insertWorkoutTemplates(rows: List<WorkoutTemplateEntity>)
    @Insert suspend fun insertPrayerLogs(rows: List<PrayerLogEntity>)
    @Insert suspend fun insertDailyTasks(rows: List<DailyTaskEntity>)
    @Insert suspend fun insertHabits(rows: List<HabitEntity>)
    @Insert suspend fun insertHabitLogs(rows: List<HabitLogEntity>)
    @Insert suspend fun insertFocusSessions(rows: List<FocusSessionEntity>)
}
