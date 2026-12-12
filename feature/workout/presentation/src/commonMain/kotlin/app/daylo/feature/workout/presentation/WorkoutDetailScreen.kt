package app.daylo.feature.workout.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.workout.presentation.resources.Res
import app.daylo.feature.workout.presentation.resources.workout_cancel
import app.daylo.feature.workout.presentation.resources.workout_delete
import app.daylo.feature.workout.presentation.resources.workout_delete_confirm
import app.daylo.feature.workout.presentation.resources.workout_delete_yes
import app.daylo.feature.workout.presentation.resources.workout_deleted
import app.daylo.feature.workout.presentation.resources.workout_exercises
import app.daylo.feature.workout.presentation.resources.workout_log_title
import app.daylo.feature.workout.presentation.resources.workout_set_number
import app.daylo.feature.workout.presentation.resources.workout_sets
import app.daylo.feature.workout.presentation.resources.workout_time_range
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun WorkoutDetailRoute(
    workoutId: Long,
    onDone: () -> Unit,
    viewModel: WorkoutDetailViewModel = koinViewModel(
        key = "workout-$workoutId",
    ) { parametersOf(workoutId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            WorkoutDetailEffect.Deleted -> {
                toast.show(getString(Res.string.workout_deleted))
                onDone()
            }
            WorkoutDetailEffect.Back -> onDone()
        }
    }
    // Deleted somewhere else (for example its last exercise was deleted).
    if (!state.loading && state.workout == null) LaunchedEffect(Unit) { onDone() }
    WorkoutDetailScreen(state, viewModel::onIntent)
}

@Composable
fun WorkoutDetailScreen(
    state: WorkoutDetailState,
    onIntent: (WorkoutDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val workout = state.workout
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val title = workout?.let { DayloFormat.longDate(it.startedAt.toLocalDateTime(TimeZone.currentSystemDefault()).date, language) }
        item {
            DayloTopBar(
                title = title ?: "",
                onBack = { onIntent(WorkoutDetailIntent.Back) },
            )
        }
        if (state.loading || workout == null) return@LazyColumn

        item {
            DayloTile(color = DayloSection.Workout.color) {
                DayloText(stringResource(Res.string.workout_log_title), style = Daylo.type.label, color = DayloPalette.Ink)
                val end = workout.endedAt ?: workout.startedAt
                DayloText(minutesText(workout.startedAt, end), style = Daylo.type.display, color = DayloPalette.Ink, maxLines = 1)
                DayloText(
                    listOf(
                        stringResource(Res.string.workout_time_range, timeOfDay(workout.startedAt), timeOfDay(end)),
                        pluralStringResource(Res.plurals.workout_exercises, state.groups.size, numbers(state.groups.size.toLong())),
                        pluralStringResource(Res.plurals.workout_sets, state.setCount, numbers(state.setCount.toLong())),
                    ).joinToString(" · "),
                    style = Daylo.type.caption,
                    color = DayloPalette.Ink,
                )
            }
        }

        items(state.groups, key = { it.exercise.id }) { group ->
            DayloCard {
                DayloText(group.exercise.name, style = Daylo.type.heading)
                group.sets.forEachIndexed { index, set ->
                    DayloListRow(
                        title = amountText(group.exercise.type, set.amount),
                        subtitle = stringResource(Res.string.workout_set_number, numbers((index + 1).toLong())),
                        showDivider = index < group.sets.lastIndex,
                    )
                }
            }
        }

        item {
            if (state.confirmDelete) {
                DayloCard {
                    DayloText(stringResource(Res.string.workout_delete_confirm), style = Daylo.type.heading)
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayloPillButton(
                            text = stringResource(Res.string.workout_delete_yes),
                            onClick = { onIntent(WorkoutDetailIntent.ConfirmDelete) },
                            color = DayloPalette.Coral,
                            modifier = Modifier.weight(1f),
                        )
                        DayloPillButton(
                            text = stringResource(Res.string.workout_cancel),
                            onClick = { onIntent(WorkoutDetailIntent.CancelDelete) },
                            color = Daylo.colors.surfaceAlt,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                DayloPillButton(
                    text = stringResource(Res.string.workout_delete),
                    onClick = { onIntent(WorkoutDetailIntent.Delete) },
                    color = Daylo.colors.surfaceAlt,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
