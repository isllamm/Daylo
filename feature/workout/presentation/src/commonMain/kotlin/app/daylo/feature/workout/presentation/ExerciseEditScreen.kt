package app.daylo.feature.workout.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.workout.domain.model.ExerciseError
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.rules.WorkoutRules
import app.daylo.feature.workout.presentation.resources.Res
import app.daylo.feature.workout.presentation.resources.exercise_cancel
import app.daylo.feature.workout.presentation.resources.exercise_delete
import app.daylo.feature.workout.presentation.resources.exercise_delete_confirm
import app.daylo.feature.workout.presentation.resources.exercise_delete_sets
import app.daylo.feature.workout.presentation.resources.exercise_delete_yes
import app.daylo.feature.workout.presentation.resources.exercise_deleted
import app.daylo.feature.workout.presentation.resources.exercise_edit_title
import app.daylo.feature.workout.presentation.resources.exercise_error_name
import app.daylo.feature.workout.presentation.resources.exercise_error_taken
import app.daylo.feature.workout.presentation.resources.exercise_name
import app.daylo.feature.workout.presentation.resources.exercise_name_hint
import app.daylo.feature.workout.presentation.resources.exercise_new_title
import app.daylo.feature.workout.presentation.resources.exercise_save
import app.daylo.feature.workout.presentation.resources.exercise_saved
import app.daylo.feature.workout.presentation.resources.exercise_type
import app.daylo.feature.workout.presentation.resources.exercise_type_locked
import app.daylo.feature.workout.presentation.resources.exercise_type_reps_hint
import app.daylo.feature.workout.presentation.resources.exercise_type_time_hint
import app.daylo.feature.workout.presentation.resources.exercise_type_weight_hint
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ExerciseEditRoute(
    exerciseId: Long?,
    onDone: () -> Unit,
    viewModel: ExerciseEditViewModel = koinViewModel(
        key = "exercise-edit-${exerciseId ?: "new"}",
    ) { parametersOf(exerciseId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ExerciseEditEffect.Saved -> {
                toast.show(getString(Res.string.exercise_saved))
                onDone()
            }
            ExerciseEditEffect.Deleted -> {
                toast.show(getString(Res.string.exercise_deleted))
                onDone()
            }
            ExerciseEditEffect.Back -> onDone()
        }
    }
    ExerciseEditScreen(state, viewModel::onIntent)
}

@Composable
fun ExerciseEditScreen(
    state: ExerciseEditState,
    onIntent: (ExerciseEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val name = remember(state.formVersion) { TextFieldState(state.name) }
    LaunchedEffect(name) { snapshotFlow { name.text.toString() }.collect { onIntent(ExerciseEditIntent.Name(it)) } }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(
                title = stringResource(if (state.isNew) Res.string.exercise_new_title else Res.string.exercise_edit_title),
                onBack = { onIntent(ExerciseEditIntent.Back) },
            )
        }
        if (state.loading) return@LazyColumn

        item { DayloSectionLabel(stringResource(Res.string.exercise_name)) }
        item {
            Column(Modifier.dayloShake(state.errors.takeIf { it.isNotEmpty() }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloTextField(
                    state = name,
                    placeholder = stringResource(Res.string.exercise_name_hint),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    onKeyboardAction = { onIntent(ExerciseEditIntent.Save) },
                    inputTransformation = InputTransformation.maxLengthTrim(WorkoutRules.NAME_MAX),
                )
                if (ExerciseError.NameMissing in state.errors) ErrorText(stringResource(Res.string.exercise_error_name))
                if (ExerciseError.NameTaken in state.errors) ErrorText(stringResource(Res.string.exercise_error_taken))
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.exercise_type)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.typeLocked) {
                    DayloText(stringResource(state.type.label()), style = Daylo.type.heading)
                    DayloText(stringResource(Res.string.exercise_type_locked), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                } else {
                    DayloSegments(
                        options = ExerciseType.entries,
                        selected = state.type,
                        onSelect = { onIntent(ExerciseEditIntent.Type(it)) },
                        label = { type -> stringResource(type.label()) },
                    )
                    DayloText(
                        stringResource(
                            when (state.type) {
                                ExerciseType.Weight -> Res.string.exercise_type_weight_hint
                                ExerciseType.Reps -> Res.string.exercise_type_reps_hint
                                ExerciseType.Time -> Res.string.exercise_type_time_hint
                            },
                        ),
                        style = Daylo.type.caption,
                        color = Daylo.colors.textMuted,
                    )
                }
            }
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.exercise_save),
                onClick = { onIntent(ExerciseEditIntent.Save) },
                enabled = !state.saving,
                color = DayloSection.Workout.color,
                icon = DayloIcons.Check,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!state.isNew) {
            item {
                if (state.confirmDelete) {
                    DayloCard {
                        DayloText(stringResource(Res.string.exercise_delete_confirm), style = Daylo.type.heading)
                        if (state.setCount > 0) {
                            DayloText(
                                pluralStringResource(Res.plurals.exercise_delete_sets, state.setCount, numbers(state.setCount.toLong())),
                                color = Daylo.colors.textMuted,
                            )
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayloPillButton(
                                text = stringResource(Res.string.exercise_delete_yes),
                                onClick = { onIntent(ExerciseEditIntent.ConfirmDelete) },
                                color = DayloPalette.Coral,
                                modifier = Modifier.weight(1f),
                            )
                            DayloPillButton(
                                text = stringResource(Res.string.exercise_cancel),
                                onClick = { onIntent(ExerciseEditIntent.CancelDelete) },
                                color = Daylo.colors.surfaceAlt,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    DayloPillButton(
                        text = stringResource(Res.string.exercise_delete),
                        onClick = { onIntent(ExerciseEditIntent.Delete) },
                        color = Daylo.colors.surfaceAlt,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    DayloText(text, style = Daylo.type.caption, color = DayloPalette.Coral)
}
