package app.daylo.core.database.expense

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Update
import app.daylo.core.database.bill.BillEntity
import app.daylo.core.database.category.CategoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/**
 * Money spent. [date] is an epoch day (local date). [billId] is set when the expense came from a paid bill.
 * Deleting a category or bill keeps its expenses, without the link.
 */
@Entity(
    tableName = "expense",
    foreignKeys = [
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = BillEntity::class, parentColumns = ["id"], childColumns = ["billId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index(value = ["date"]), Index(value = ["categoryId"]), Index(value = ["billId"])],
)
@Serializable
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountPiasters: Long,
    val categoryId: Long?,
    val note: String,
    val date: Long,
    val billId: Long?,
    val createdAt: Long,
    /**
     * The receipt photo's file name in the app's own folder, or null. Only the name is kept,
     * because the folder's full path can change when the app updates (on iOS).
     */
    val receipt: String? = null,
)

@Dao
interface ExpenseDao {
    /** Newest first. Both days are included. */
    @Query("SELECT * FROM expense WHERE date >= :fromDay AND date <= :toDay ORDER BY date DESC, createdAt DESC, id DESC")
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amountPiasters), 0) FROM expense WHERE date >= :fromDay AND date <= :toDay")
    fun observeTotalBetween(fromDay: Long, toDay: Long): Flow<Long>

    @Query("SELECT categoryId FROM expense WHERE categoryId IS NOT NULL ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun lastCategoryId(): Long?

    @Query("SELECT * FROM expense WHERE id = :id")
    suspend fun byId(id: Long): ExpenseEntity?

    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Query("DELETE FROM expense WHERE id = :id")
    suspend fun delete(id: Long)
}
