package app.daylo.feature.workout.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloBreathing
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.workout.domain.model.BuiltInRoutinePreset
import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.rules.Progress
import app.daylo.feature.workout.domain.model.WorkoutSummary
import app.daylo.feature.workout.presentation.resources.Res
import app.daylo.feature.workout.presentation.resources.workout_add_exercise
import app.daylo.feature.workout.presentation.resources.workout_continue
import app.daylo.feature.workout.presentation.resources.workout_empty_body
import app.daylo.feature.workout.presentation.resources.workout_empty_title
import app.daylo.feature.workout.presentation.resources.workout_exercise_last
import app.daylo.feature.workout.presentation.resources.workout_exercise_never
import app.daylo.feature.workout.presentation.resources.workout_exercises
import app.daylo.feature.workout.presentation.resources.workout_open_started
import app.daylo.feature.workout.presentation.resources.workout_open_title
import app.daylo.feature.workout.presentation.resources.workout_progress
import app.daylo.feature.workout.presentation.resources.workout_progress_caption
import app.daylo.feature.workout.presentation.resources.workout_progress_chart
import app.daylo.feature.workout.presentation.resources.workout_progress_none
import app.daylo.feature.workout.presentation.resources.workout_recent
import app.daylo.feature.workout.presentation.resources.workout_routine_full_body
import app.daylo.feature.workout.presentation.resources.workout_routine_legs
import app.daylo.feature.workout.presentation.resources.workout_routine_pull
import app.daylo.feature.workout.presentation.resources.workout_routine_push
import app.daylo.feature.workout.presentation.resources.workout_routines_title
import app.daylo.feature.workout.presentation.resources.workout_sets
import app.daylo.feature.workout.presentation.resources.workout_start
import app.daylo.feature.workout.presentation.resources.workout_your_exercises
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun WorkoutRoute(
    header: @Composable () -> Unit,
    onOpenLog: (workoutId: Long) -> Unit,
    onOpenHistory: (workoutId: Long) -> Unit,
    onAddExercise: () -> Unit,
    onOpenExercise: (exerciseId: Long) -> Unit,
    viewModel: WorkoutViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is WorkoutEffect.OpenLog -> onOpenLog(effect.workoutId)
            is WorkoutEffect.OpenHistory -> onOpenHistory(effect.workoutId)
            WorkoutEffect.AddExercise -> onAddExercise()
            is WorkoutEffect.OpenExercise -> onOpenExercise(effect.exerciseId)
        }
    }
    WorkoutScreen(state, viewModel::onIntent, header)
}

@Composable
fun WorkoutScreen(
    state: WorkoutState,
    onIntent: (WorkoutIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val now by rememberNow()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { header() }
        if (state.loading) {
            item { DayloLoadingCards(count = 3) }
            return@LazyColumn
        }
        if (state.isEmpty) {
            item {
                DayloCard {
                    DayloEmptyState(
                        icon = DayloIcons.Lift,
                        color = DayloSection.Workout.color,
                        title = stringResource(Res.string.workout_empty_title),
                        body = stringResource(Res.string.workout_empty_body),
                        actionText = stringResource(Res.string.workout_start),
                        onAction = { onIntent(WorkoutIntent.Start) },
                    )
                }
            }
            return@LazyColumn
        }

        item {
            val open = state.open
            if (open == null) {
                DayloPillButton(
                    text = stringResource(Res.string.workout_start),
                    onClick = { onIntent(WorkoutIntent.Start) },
                    enabled = !state.starting,
                    color = DayloSection.Workout.color,
                    icon = DayloIcons.Lift,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OpenWorkoutCard(open, now, onContinue = { onIntent(WorkoutIntent.Start) })
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.workout_routines_title)) }
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BuiltInRoutinePreset.all.forEach { preset ->
                    val label = stringResource(
                        when (preset.id) {
                            "push" -> Res.string.workout_routine_push
                            "pull" -> Res.string.workout_routine_pull
                            "legs" -> Res.string.workout_routine_legs
                            else -> Res.string.workout_routine_full_body
                        },
                    )
                    DayloChoiceChip(
                        text = label,
                        selected = false,
                        onClick = { onIntent(WorkoutIntent.StartPreset(preset.exercises)) },
                        showDot = false,
                    )
                }
                state.templates.forEach { template ->
                    DayloChoiceChip(
                        text = template.name,
                        selected = false,
                        onClick = { onIntent(WorkoutIntent.StartTemplate(template.id)) },
                        showDot = false,
                    )
                }
            }
        }

        val chartExercise = state.chartExercise
        if (chartExercise != null) {
            item { ProgressTile(state.doneExercises, chartExercise, state.chart, onIntent) }
        }

        if (state.recent.isNotEmpty()) {
            item { DayloSectionLabel(stringResource(Res.string.workout_recent)) }
            item { RecentList(state.recent, now, onIntent) }
        }

        item { DayloSectionLabel(stringResource(Res.string.workout_your_exercises)) }
        item { ExerciseList(state.exercises, now, onIntent) }
    }
}

@Composable
private fun OpenWorkoutCard(open: OpenWorkout, now: Instant, onContinue: () -> Unit) {
    val numbers = LocalDayloNumbers.current
    DayloCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.dayloBreathing()) {
                DayloIconSquare(DayloIcons.Lift, DayloSection.Workout.color)
            }
            Column(Modifier.weight(1f)) {
                DayloText(stringResource(Res.string.workout_open_title), style = Daylo.type.heading)
                DayloText(
                    listOf(
                        stringResource(Res.string.workout_open_started, timeOfDay(open.startedAt)),
                        minutesText(open.startedAt, now),
                        pluralStringResource(Res.plurals.workout_sets, open.setCount, numbers(open.setCount.toLong())),
                    ).joinToString(" · "),
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                )
            }
        }
        DayloPillButton(
            text = stringResource(Res.string.workout_continue),
            onClick = onContinue,
            color = DayloSection.Workout.color,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
}

/** The workout progress card: one exercise's best set each week, with chips to pick the exercise. */
@Composable
private fun ProgressTile(exercises: List<Exercise>, exercise: Exercise, chart: List<Int>, onIntent: (WorkoutIntent) -> Unit) {
    val accent = DayloSection.Workout.accent()
    DayloTile(color = accent) {
        DayloText(stringResource(Res.string.workout_progress), style = Daylo.type.label, color = Daylo.colors.textMuted)
        if (exercises.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                exercises.forEach { each ->
                    DayloChoiceChip(
                        text = each.name,
                        selected = each.id == exercise.id,
                        onClick = { onIntent(WorkoutIntent.ShowProgress(each.id)) },
                        color = accent,
                        showDot = false,
                    )
                }
            }
        }
        val latest = chart.lastOrNull { it > 0 }
        DayloText(
            latest?.let { scoreText(exercise.type, it) } ?: exercise.name,
            style = Daylo.type.display,
            maxLines = 1,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (latest != null && exercises.size <= 1) DayloText(exercise.name, style = Daylo.type.heading, maxLines = 1)
        if (chart.all { it == 0 }) {
            DayloText(stringResource(Res.string.workout_progress_none), color = Daylo.colors.textMuted)
        } else {
            WeekBars(chart, exercise, Modifier.padding(top = 12.dp))
        }
        DayloText(
            stringResource(Res.string.workout_progress_caption, LocalDayloNumbers.current(Progress.WEEKS.toLong())),
            style = Daylo.type.caption,
            color = Daylo.colors.textMuted,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/**
 * One bar per week with its value above it. Bars start from just under the lowest week,
 * so a climb from 60 to 70 kg is easy to see. Empty weeks show a small stub.
 */
@Composable
private fun WeekBars(values: List<Int>, exercise: Exercise, modifier: Modifier = Modifier) {
    val accent = DayloSection.Workout.accent()
    val filled = values.filter { it > 0 }
    val max = filled.max()
    val min = filled.min()
    val description = stringResource(Res.string.workout_progress_chart, exercise.name) + ": " +
        values.map { if (it > 0) scoreText(exercise.type, it) else "–" }.joinToString(", ")
    Row(
        modifier.fillMaxWidth().height(128.dp).clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEach { value ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (value > 0) {
                    DayloText(shortScore(exercise, value), style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1)
                }
                val share = when {
                    value <= 0 -> 0f
                    max == min -> 1f
                    else -> 0.25f + 0.75f * (value - min) / (max - min)
                }
                Box(
                    Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth()
                        .height(if (value <= 0) 6.dp else (88 * share).dp.coerceAtLeast(10.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (value <= 0) accent.copy(alpha = 0.18f) else accent),
                )
            }
        }
    }
}

/** The number above a bar, without its unit so it fits: "62.5", "12" or "1:30". */
@Composable
private fun shortScore(exercise: Exercise, value: Int): String = when (exercise.type) {
    ExerciseType.Weight -> kgNumber(value)
    ExerciseType.Reps -> LocalDayloNumbers.current(value.toLong())
    ExerciseType.Time -> clockSeconds(value)
}

@Composable
private fun RecentList(workouts: List<WorkoutSummary>, now: Instant, onIntent: (WorkoutIntent) -> Unit) {
    val numbers = LocalDayloNumbers.current
    DayloCard {
        workouts.forEachIndexed { index, workout ->
            val names = workout.exerciseNames
            val title = names.take(2).joinToString(", ") + if (names.size > 2) " +" + numbers((names.size - 2).toLong()) else ""
            DayloListRow(
                title = title,
                subtitle = listOf(
                    pluralStringResource(Res.plurals.workout_exercises, names.size, numbers(names.size.toLong())),
                    minutesText(workout.startedAt, workout.endedAt),
                ).joinToString(" · "),
                leading = { DayloIconSquare(DayloIcons.Lift, DayloSection.Workout.color) },
                trailing = { DayloText(dayText(workout.startedAt, now), style = Daylo.type.caption, color = Daylo.colors.textMuted) },
                onClick = { onIntent(WorkoutIntent.OpenHistory(workout.id)) },
                showDivider = index < workouts.lastIndex,
            )
        }
    }
}

@Composable
private fun ExerciseList(exercises: List<Exercise>, now: Instant, onIntent: (WorkoutIntent) -> Unit) {
    DayloCard {
        exercises.forEach { exercise ->
            val last = exercise.lastDone
            DayloListRow(
                title = exercise.name,
                subtitle = stringResource(exercise.type.label()) + " · " + if (last == null) {
                    stringResource(Res.string.workout_exercise_never)
                } else {
                    stringResource(Res.string.workout_exercise_last, dayText(last, now))
                },
                trailing = { DayloIcon(DayloIcons.Chevron, contentDescription = null, tint = Daylo.colors.textMuted) },
                onClick = { onIntent(WorkoutIntent.OpenExercise(exercise.id)) },
                showDivider = true,
            )
        }
        DayloPillButton(
            text = stringResource(Res.string.workout_add_exercise),
            onClick = { onIntent(WorkoutIntent.AddExercise) },
            icon = DayloIcons.Plus,
            color = Daylo.colors.surfaceAlt,
            modifier = Modifier.fillMaxWidth().padding(top = if (exercises.isEmpty()) 0.dp else 12.dp),
        )
    }
}
