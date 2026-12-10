package app.daylo.core.database.water

import kotlinx.serialization.Serializable
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/** One glass (or bottle) of water. [at] is an instant in epoch milliseconds; a day's total is a sum, so undo is a delete. */
@Entity(tableName = "water_entry", indices = [Index(value = ["at"])])
@Serializable
data class WaterEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val at: Long,
)

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_entry WHERE at >= :fromMillis AND at < :toMillis ORDER BY at DESC, id DESC")
    fun observeBetween(fromMillis: Long, toMillis: Long): Flow<List<WaterEntryEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_entry WHERE at >= :fromMillis AND at < :toMillis")
    suspend fun totalBetween(fromMillis: Long, toMillis: Long): Int

    @Insert
    suspend fun insert(entry: WaterEntryEntity): Long

    @Query("DELETE FROM water_entry WHERE id = :id")
    suspend fun delete(id: Long)
}
