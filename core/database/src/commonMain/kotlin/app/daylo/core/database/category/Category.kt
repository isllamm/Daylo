package app.daylo.core.database.category

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/**
 * An expense category. Built-in ones have a [key] (for example "food") so the app can show
 * the name in English or Arabic; ones the user makes have no key and keep the typed [name].
 */
@Entity(tableName = "category", indices = [Index(value = ["key"], unique = true)])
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

    @Query("SELECT COUNT(*) FROM category")
    suspend fun count(): Int
}
