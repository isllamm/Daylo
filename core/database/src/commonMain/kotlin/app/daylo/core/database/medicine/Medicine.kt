package app.daylo.core.database.medicine

import kotlinx.serialization.Serializable
import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/**
 * A medicine. Dates are epoch days (local dates); [stockCount] is null when stock is not tracked.
 * [dose] is the user's own text, such as "1 tablet" or "500 mg".
 */
@Entity(tableName = "medicine")
@Serializable
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dose: String,
    /** How much of the stock one dose uses. */
    val perDose: Int,
    val stockCount: Int?,
    /** A warning shows when the stock is at or below this. */
    val refillAt: Int,
    val startDate: Long,
    val endDate: Long?,
    val active: Boolean,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "0") val strongAlert: Boolean = false,
)

/** One reminder time of a medicine, as minutes after midnight in local time, on [days] (bit 0 = Monday ... bit 6 = Sunday). */
@Entity(
    tableName = "medicine_schedule",
    foreignKeys = [
        ForeignKey(entity = MedicineEntity::class, parentColumns = ["id"], childColumns = ["medicineId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["medicineId"])],
)
@Serializable
data class MedicineScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicineId: Long,
    val minuteOfDay: Int,
    val days: Int,
)

/** What happened to one planned dose. Doses with no row are still open (or missed once their day is over). */
@Entity(
    tableName = "dose_log",
    foreignKeys = [
        ForeignKey(entity = MedicineEntity::class, parentColumns = ["id"], childColumns = ["medicineId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [
        Index(value = ["medicineId", "scheduledDate", "scheduledMinute"], unique = true),
        Index(value = ["scheduledDate"]),
    ],
)
@Serializable
data class DoseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicineId: Long,
    val scheduledDate: Long,
    val scheduledMinute: Int,
    /** "taken" or "skipped". */
    val status: String,
    val actedAt: Long,
)

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicine WHERE active = 1 ORDER BY name COLLATE NOCASE, id")
    fun observeActive(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicine_schedule ORDER BY minuteOfDay")
    fun observeSchedules(): Flow<List<MedicineScheduleEntity>>

    @Query("SELECT * FROM medicine WHERE active = 1 ORDER BY name COLLATE NOCASE, id")
    suspend fun active(): List<MedicineEntity>

    @Query("SELECT * FROM medicine_schedule ORDER BY minuteOfDay")
    suspend fun schedules(): List<MedicineScheduleEntity>

    @Query("SELECT * FROM medicine WHERE id = :id")
    suspend fun medicine(id: Long): MedicineEntity?

    @Query("SELECT * FROM medicine_schedule WHERE medicineId = :medicineId ORDER BY minuteOfDay")
    suspend fun schedulesOf(medicineId: Long): List<MedicineScheduleEntity>

    @Insert
    suspend fun insert(medicine: MedicineEntity): Long

    @Update
    suspend fun update(medicine: MedicineEntity)

    @Query("DELETE FROM medicine WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertSchedules(schedules: List<MedicineScheduleEntity>)

    @Query("DELETE FROM medicine_schedule WHERE medicineId = :medicineId")
    suspend fun deleteSchedules(medicineId: Long)

    /** Adds [change] (negative to take away) to a tracked stock. Stock never goes below zero. */
    @Query("UPDATE medicine SET stockCount = MAX(0, stockCount + :change) WHERE id = :id AND stockCount IS NOT NULL")
    suspend fun changeStock(id: Long, change: Int)
}

@Dao
interface DoseLogDao {
    @Query("SELECT * FROM dose_log WHERE scheduledDate BETWEEN :fromDay AND :toDay")
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<DoseLogEntity>>

    /** Emits on every change to the table; the value itself does not matter. */
    @Query("SELECT COUNT(*) FROM dose_log")
    fun observeChanges(): Flow<Int>

    @Query("SELECT * FROM dose_log WHERE scheduledDate >= :fromDay")
    suspend fun since(fromDay: Long): List<DoseLogEntity>

    @Query("SELECT * FROM dose_log WHERE medicineId = :medicineId AND scheduledDate = :day AND scheduledMinute = :minute")
    suspend fun find(medicineId: Long, day: Long, minute: Int): DoseLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(log: DoseLogEntity)

    @Query("DELETE FROM dose_log WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM dose_log WHERE medicineId = :medicineId")
    suspend fun deleteFor(medicineId: Long)
}
