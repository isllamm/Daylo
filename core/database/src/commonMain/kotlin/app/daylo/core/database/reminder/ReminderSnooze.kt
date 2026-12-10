package app.daylo.core.database.reminder

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query

/**
 * "Snooze" on a reminder. Kept in the database so a snoozed reminder still comes back after a restart.
 * [occurrence] is the local date and time the reminder was for (ISO text), [until] is epoch milliseconds.
 */
@Entity(tableName = "reminder_snooze")
data class ReminderSnoozeEntity(
    @PrimaryKey val occurrenceKey: String,
    val ruleKey: String,
    val occurrence: String,
    val until: Long,
)

@Dao
interface ReminderSnoozeDao {
    @Query("SELECT * FROM reminder_snooze")
    suspend fun all(): List<ReminderSnoozeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(snooze: ReminderSnoozeEntity)

    @Query("DELETE FROM reminder_snooze WHERE occurrenceKey = :occurrenceKey")
    suspend fun delete(occurrenceKey: String)

    @Query("DELETE FROM reminder_snooze WHERE until < :beforeMillis")
    suspend fun deleteEndedBefore(beforeMillis: Long)
}
