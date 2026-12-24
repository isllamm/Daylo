package app.daylo.core.database.workout

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** A reusable workout routine (e.g. Push Day, Pull Day, Legs) referencing exercise IDs as CSV. */
@Entity(tableName = "workout_template")
@Serializable
data class WorkoutTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val exerciseIdsCsv: String,
    val createdAt: Long,
)

@Dao
interface WorkoutTemplateDao {
    @Query("SELECT * FROM workout_template ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT * FROM workout_template WHERE id = :id")
    suspend fun byId(id: Long): WorkoutTemplateEntity?

    @Insert
    suspend fun insert(template: WorkoutTemplateEntity): Long

    @Update
    suspend fun update(template: WorkoutTemplateEntity)

    @Query("DELETE FROM workout_template WHERE id = :id")
    suspend fun delete(id: Long)
}
