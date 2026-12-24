package app.daylo.feature.workout.data.repository

import app.daylo.core.common.AppClock
import app.daylo.core.database.workout.WorkoutTemplateDao
import app.daylo.core.database.workout.WorkoutTemplateEntity
import app.daylo.feature.workout.domain.model.WorkoutTemplate
import app.daylo.feature.workout.domain.repository.WorkoutTemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomWorkoutTemplateRepository(
    private val dao: WorkoutTemplateDao,
    private val clock: AppClock,
) : WorkoutTemplateRepository {
    override fun observeTemplates(): Flow<List<WorkoutTemplate>> =
        dao.observeAll().map { rows ->
            rows.map { row ->
                WorkoutTemplate(
                    id = row.id,
                    name = row.name,
                    exerciseIds = row.exerciseIdsCsv
                        .split(',')
                        .mapNotNull { it.trim().toLongOrNull() },
                )
            }
        }

    override suspend fun saveTemplate(name: String, exerciseIds: List<Long>): Long =
        dao.insert(
            WorkoutTemplateEntity(
                name = name,
                exerciseIdsCsv = exerciseIds.joinToString(","),
                createdAt = clock.now().toEpochMilliseconds(),
            ),
        )

    override suspend fun deleteTemplate(id: Long) = dao.delete(id)
}
