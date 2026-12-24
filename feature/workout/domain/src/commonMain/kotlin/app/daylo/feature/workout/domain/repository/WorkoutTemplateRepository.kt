package app.daylo.feature.workout.domain.repository

import app.daylo.feature.workout.domain.model.WorkoutTemplate
import kotlinx.coroutines.flow.Flow

interface WorkoutTemplateRepository {
    fun observeTemplates(): Flow<List<WorkoutTemplate>>
    suspend fun saveTemplate(name: String, exerciseIds: List<Long>): Long
    suspend fun deleteTemplate(id: Long)
}
