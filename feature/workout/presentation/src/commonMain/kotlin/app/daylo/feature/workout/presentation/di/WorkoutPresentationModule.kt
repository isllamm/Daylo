package app.daylo.feature.workout.presentation.di

import app.daylo.feature.workout.presentation.ExerciseEditStore
import app.daylo.feature.workout.presentation.ExerciseEditViewModel
import app.daylo.feature.workout.presentation.WorkoutDetailStore
import app.daylo.feature.workout.presentation.WorkoutDetailViewModel
import app.daylo.feature.workout.presentation.WorkoutLogStore
import app.daylo.feature.workout.presentation.WorkoutLogViewModel
import app.daylo.feature.workout.presentation.WorkoutStore
import app.daylo.feature.workout.presentation.WorkoutViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val workoutPresentationModule = module {
    factory { WorkoutStore(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { WorkoutViewModel(get()) }

    viewModel { params ->
        WorkoutLogViewModel(
            WorkoutLogStore(
                workoutId = params.get<Long>(),
                getWorkout = get(),
                observeExercises = get(),
                observeWorkoutSets = get(),
                getLastSet = get(),
                getOrCreateSuggestedExercise = get(),
                logSet = get(),
                isPersonalRecord = get(),
                deleteSetUseCase = get(),
                finishWorkout = get(),
                observeRestSeconds = get(),
                setRestSeconds = get(),
                clock = get(),
            ),
        )
    }

    viewModel { params ->
        WorkoutDetailViewModel(
            WorkoutDetailStore(
                workoutId = params.get<Long>(),
                observeWorkout = get(),
                observeWorkoutSets = get(),
                observeExercises = get(),
                deleteWorkout = get(),
            ),
        )
    }

    viewModel { params ->
        ExerciseEditViewModel(
            ExerciseEditStore(
                exerciseId = params.getOrNull<Long>(),
                getExercise = get(),
                saveExercise = get(),
                deleteExercise = get(),
            ),
        )
    }
}
