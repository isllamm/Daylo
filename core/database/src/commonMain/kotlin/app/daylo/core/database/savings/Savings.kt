package app.daylo.core.database.savings

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** Something to save up for. [deadline] is an epoch day, or null for no date. */
@Entity(tableName = "savings_goal")
@Serializable
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetPiasters: Long,
    val deadline: Long?,
    val createdAt: Long,
)

/** Money put in (positive) or taken out (negative). A goal's progress is the sum of its entries. */
@Entity(
    tableName = "savings_entry",
    foreignKeys = [
        ForeignKey(entity = SavingsGoalEntity::class, parentColumns = ["id"], childColumns = ["goalId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["goalId"])],
)
@Serializable
data class SavingsEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amountPiasters: Long,
    val at: Long,
    val note: String,
)

data class GoalTotal(val goalId: Long, val total: Long)

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings_goal ORDER BY createdAt, id")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT goalId, COALESCE(SUM(amountPiasters), 0) AS total FROM savings_entry GROUP BY goalId")
    fun observeTotals(): Flow<List<GoalTotal>>

    @Query("SELECT * FROM savings_entry WHERE goalId = :goalId ORDER BY at DESC, id DESC")
    fun observeEntries(goalId: Long): Flow<List<SavingsEntryEntity>>

    @Query("SELECT COALESCE(SUM(amountPiasters), 0) FROM savings_entry WHERE goalId = :goalId")
    suspend fun total(goalId: Long): Long

    @Query("SELECT * FROM savings_goal WHERE id = :id")
    suspend fun goal(id: Long): SavingsGoalEntity?

    @Insert
    suspend fun insertGoal(goal: SavingsGoalEntity): Long

    @Update
    suspend fun updateGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goal WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    @Insert
    suspend fun insertEntry(entry: SavingsEntryEntity): Long

    @Query("DELETE FROM savings_entry WHERE id = :id")
    suspend fun deleteEntry(id: Long)
}
