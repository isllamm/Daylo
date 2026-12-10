package app.daylo.core.database.category

import kotlinx.serialization.Serializable
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/**
 * An expense category. Built-in ones have a [key] (for example "food") so the app can show
 * the name in English or Arabic; ones the user makes have no key and keep the typed [name].
 */
@Entity(tableName = "category", indices = [Index(value = ["key"], unique = true)])
@Serializable
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String?,
    val name: String,
    val icon: String,
    val colorArgb: Long,
    val sortOrder: Int,
)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM category ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert
    suspend fun insertAll(categories: List<CategoryEntity>)

    /** Adds the built-in categories that are missing; ones already there (same key) stay as they are. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(categories: List<CategoryEntity>)

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Query("SELECT * FROM category WHERE id = :id")
    suspend fun byId(id: Long): CategoryEntity?

    @Query("SELECT * FROM category WHERE `key` = :key")
    suspend fun byKey(key: String): CategoryEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM category")
    suspend fun maxSortOrder(): Int

    @Query("SELECT COUNT(*) FROM category")
    suspend fun count(): Int
}
