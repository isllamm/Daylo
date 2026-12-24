package app.daylo.core.database.expense

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/**
 * An expense detected offline from an Egyptian bank or wallet notification (via NotificationListenerService).
 * Stays in PENDING until the user taps Confirm (which creates a real Expense) or Dismiss.
 */
@Entity(
    tableName = "captured_tx",
    indices = [Index(value = ["dedupeKey"], unique = true), Index(value = ["status"])],
)
@Serializable
data class CapturedTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dedupeKey: String,
    val provider: String,
    val merchant: String,
    val amountPiasters: Long,
    val suggestedCategoryKey: String,
    val date: Long,
    val capturedAt: Long,
    val status: String = STATUS_PENDING,
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_CONFIRMED = "CONFIRMED"
        const val STATUS_DISMISSED = "DISMISSED"
    }
}

@Dao
interface CapturedTransactionDao {
    @Query("SELECT * FROM captured_tx WHERE status = 'PENDING' ORDER BY capturedAt DESC, id DESC")
    fun observePending(): Flow<List<CapturedTransactionEntity>>

    @Query("SELECT * FROM captured_tx WHERE id = :id")
    suspend fun byId(id: Long): CapturedTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: CapturedTransactionEntity): Long

    @Query("UPDATE captured_tx SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)
}
