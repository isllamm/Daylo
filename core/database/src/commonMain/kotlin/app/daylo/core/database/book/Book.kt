package app.daylo.core.database.book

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
 * A book on the reading list. [status] is "want", "reading" or "finished".
 * [startedOn] and [finishedOn] are epoch days; [createdAt] and [updatedAt] are epoch milliseconds.
 */
@Entity(tableName = "book", indices = [Index(value = ["status"])])
@Serializable
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val status: String,
    val totalPages: Int?,
    val currentPage: Int,
    val rating: Int?,
    val startedOn: Long?,
    val finishedOn: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Dao
interface BookDao {
    /** The last touched first. */
    @Query("SELECT * FROM book ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM book WHERE id = :id")
    fun observeById(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM book WHERE status = 'reading' ORDER BY updatedAt DESC, id DESC LIMIT 1")
    fun observeReadingNow(): Flow<BookEntity?>

    @Query("SELECT * FROM book WHERE id = :id")
    suspend fun byId(id: Long): BookEntity?

    @Insert
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Query("DELETE FROM book WHERE id = :id")
    suspend fun delete(id: Long)
}
