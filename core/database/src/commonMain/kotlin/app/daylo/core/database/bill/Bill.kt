package app.daylo.core.database.bill

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/**
 * A bill or subscription that comes back every cycle.
 * - [kind]: "bill" or "subscription".
 * - [cycle]: "weekly", "monthly", "yearly" or "days" (every [everyDays] days).
 * - [anchorDay]: the day of the month it was set up for, so a bill on the 31st comes back on the 31st
 *   (or the last day of shorter months).
 * - [nextDue]: epoch day of the next unpaid date.
 * - The reminder fires [remindDaysBefore] days before, at [remindMinute] minutes after midnight.
 * Paying it writes an expense in the built-in "bills" category.
 */
@Entity(tableName = "bill", indices = [Index(value = ["nextDue"])])
@Serializable
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountPiasters: Long,
    val kind: String,
    val cycle: String,
    val everyDays: Int,
    val anchorDay: Int,
    val nextDue: Long,
    val remindDaysBefore: Int,
    val remindMinute: Int,
    val active: Boolean,
    val createdAt: Long,
)

@Dao
interface BillDao {
    /** Active bills first, each group by next due date. */
    @Query("SELECT * FROM bill ORDER BY active DESC, nextDue, name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bill WHERE active = 1 ORDER BY nextDue, id")
    suspend fun active(): List<BillEntity>

    @Query("SELECT * FROM bill WHERE id = :id")
    suspend fun byId(id: Long): BillEntity?

    @Insert
    suspend fun insert(bill: BillEntity): Long

    @Update
    suspend fun update(bill: BillEntity)

    @Query("DELETE FROM bill WHERE id = :id")
    suspend fun delete(id: Long)
}
