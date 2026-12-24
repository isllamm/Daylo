package app.daylo.feature.workout.data.di

import app.daylo.feature.workout.api.WorkoutAssistantApi
import app.daylo.feature.workout.data.api.WorkoutAssistantApiImpl
import app.daylo.feature.workout.data.repository.RoomWorkoutRepository
import app.daylo.feature.workout.data.repository.RoomWorkoutTemplateRepository
import app.daylo.feature.workout.domain.repository.WorkoutRepository
import app.daylo.feature.workout.domain.repository.WorkoutTemplateRepository
import app.daylo.feature.workout.domain.usecase.DeleteExerciseUseCase
import app.daylo.feature.workout.domain.usecase.DeleteSetUseCase
import app.daylo.feature.workout.domain.usecase.DeleteWorkoutTemplateUseCase
import app.daylo.feature.workout.domain.usecase.DeleteWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.FinishWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.GetExerciseUseCase
import app.daylo.feature.workout.domain.usecase.GetLastSetUseCase
import app.daylo.feature.workout.domain.usecase.GetOrCreateSuggestedExerciseUseCase
import app.daylo.feature.workout.domain.usecase.GetWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.IsPersonalRecordUseCase
import app.daylo.feature.workout.domain.usecase.LogSetUseCase
import app.daylo.feature.workout.domain.usecase.ObserveExerciseSetsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveExercisesUseCase
import app.daylo.feature.workout.domain.usecase.ObserveOpenWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.ObserveRecentWorkoutsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveRestSecondsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutSetsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutTemplatesUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.SaveExerciseUseCase
import app.daylo.feature.workout.domain.usecase.SaveWorkoutTemplateUseCase
import app.daylo.feature.workout.domain.usecase.SetRestSecondsUseCase
import app.daylo.feature.workout.domain.usecase.StartRoutinePresetUseCase
import app.daylo.feature.workout.domain.usecase.StartWorkoutUseCase
import org.koin.dsl.module

val workoutDataModule = module {
    single<WorkoutRepository> { RoomWorkoutRepository(get(), get(), get(), get()) }
    single<WorkoutTemplateRepository> { RoomWorkoutTemplateRepository(get(), get()) }
    factory<WorkoutAssistantApi> { WorkoutAssistantApiImpl(get(), get()) }

    factory { ObserveExercisesUseCase(get()) }
    factory { GetExerciseUseCase(get()) }
    factory { GetOrCreateSuggestedExerciseUseCase(get()) }
    factory { DeleteExerciseUseCase(get()) }
    factory { ObserveOpenWorkoutUseCase(get()) }
    factory { ObserveRecentWorkoutsUseCase(get()) }
    factory { ObserveWorkoutUseCase(get()) }
    factory { GetWorkoutUseCase(get()) }
    factory { DeleteWorkoutUseCase(get()) }
    factory { ObserveWorkoutSetsUseCase(get()) }
    factory { ObserveExerciseSetsUseCase(get()) }
    factory { GetLastSetUseCase(get()) }
    factory { DeleteSetUseCase(get()) }
    factory { ObserveRestSecondsUseCase(get()) }
    factory { SetRestSecondsUseCase(get()) }
    factory { StartWorkoutUseCase(get(), get()) }
    factory { FinishWorkoutUseCase(get(), get()) }
    factory { LogSetUseCase(get(), get()) }
    factory { SaveExerciseUseCase(get()) }
    factory { ObserveWorkoutTemplatesUseCase(get()) }
    factory { SaveWorkoutTemplateUseCase(get()) }
    factory { DeleteWorkoutTemplateUseCase(get()) }
    factory { StartRoutinePresetUseCase(get(), get()) }
    factory { IsPersonalRecordUseCase(get()) }
}
