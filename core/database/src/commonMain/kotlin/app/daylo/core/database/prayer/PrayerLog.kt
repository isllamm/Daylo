package app.daylo.core.database.prayer

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** One completed obligatory prayer on [date] (epoch day). */
@Entity(
    tableName = "prayer_log",
    indices = [Index(value = ["date", "prayer"], unique = true)],
)
@Serializable
data class PrayerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val prayer: String,
    val prayedAt: Long,
)

@Dao
interface PrayerLogDao {
    @Query("SELECT * FROM prayer_log WHERE date = :date ORDER BY id")
    fun observeDate(date: Long): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_log WHERE date = :date ORDER BY id")
    suspend fun forDate(date: Long): List<PrayerLogEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entry: PrayerLogEntity): Long

    @Query("DELETE FROM prayer_log WHERE date = :date AND prayer = :prayer")
    suspend fun delete(date: Long, prayer: String)
}
