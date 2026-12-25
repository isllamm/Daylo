package app.daylo.feature.workout.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloFoilStyle
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloStepper
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.dayloConfetti
import app.daylo.core.designsystem.component.dayloFoil
import app.daylo.core.designsystem.component.dayloGlowBorder
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.dayloPulse
import app.daylo.core.designsystem.component.dayloShockwave
import app.daylo.core.designsystem.component.dayloTextShine
import app.daylo.core.designsystem.component.rememberDayloConfettiState
import app.daylo.core.designsystem.component.rememberDayloShockwaveState
import app.daylo.core.designsystem.component.rememberDayloTiltState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.rules.WorkoutRules
import app.daylo.feature.workout.presentation.resources.Res
import app.daylo.feature.workout.presentation.resources.workout_delete_set
import app.daylo.feature.workout.presentation.resources.workout_dropped
import app.daylo.feature.workout.presentation.resources.workout_finish
import app.daylo.feature.workout.presentation.resources.workout_finish_confirm
import app.daylo.feature.workout.presentation.resources.workout_finish_yes
import app.daylo.feature.workout.presentation.resources.workout_finished
import app.daylo.feature.workout.presentation.resources.workout_first_time
import app.daylo.feature.workout.presentation.resources.workout_keep_going
import app.daylo.feature.workout.presentation.resources.workout_last_set
import app.daylo.feature.workout.presentation.resources.workout_last_time
import app.daylo.feature.workout.presentation.resources.workout_log_set
import app.daylo.feature.workout.presentation.resources.workout_log_title
import app.daylo.feature.workout.presentation.resources.workout_new_exercise
import app.daylo.feature.workout.presentation.resources.workout_no_sets
import app.daylo.feature.workout.presentation.resources.workout_open_started
import app.daylo.feature.workout.presentation.resources.workout_pick
import app.daylo.feature.workout.presentation.resources.workout_pr_badge
import app.daylo.feature.workout.presentation.resources.workout_pr_toast
import app.daylo.feature.workout.presentation.resources.workout_repeat
import app.daylo.feature.workout.presentation.resources.workout_reps_label
import app.daylo.feature.workout.presentation.resources.workout_rest
import app.daylo.feature.workout.presentation.resources.workout_rest_close
import app.daylo.feature.workout.presentation.resources.workout_rest_less
import app.daylo.feature.workout.presentation.resources.workout_rest_more
import app.daylo.feature.workout.presentation.resources.workout_rest_over
import app.daylo.feature.workout.presentation.resources.workout_rest_skip
import app.daylo.feature.workout.presentation.resources.workout_set_number
import app.daylo.feature.workout.presentation.resources.workout_suggest_bench
import app.daylo.feature.workout.presentation.resources.workout_suggest_deadlift
import app.daylo.feature.workout.presentation.resources.workout_suggest_plank
import app.daylo.feature.workout.presentation.resources.workout_suggest_press
import app.daylo.feature.workout.presentation.resources.workout_suggest_pullup
import app.daylo.feature.workout.presentation.resources.workout_suggest_pushup
import app.daylo.feature.workout.presentation.resources.workout_suggest_row
import app.daylo.feature.workout.presentation.resources.workout_suggest_squat
import app.daylo.feature.workout.presentation.resources.workout_suggest_title
import app.daylo.feature.workout.presentation.resources.workout_this_workout
import app.daylo.feature.workout.presentation.resources.workout_time_label
import app.daylo.feature.workout.presentation.resources.workout_weight_label
import app.daylo.feature.workout.presentation.resources.workout_weight_less
import app.daylo.feature.workout.presentation.resources.workout_weight_more
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration

@Composable
fun WorkoutLogRoute(
    workoutId: Long,
    onNewExercise: () -> Unit,
    onDone: () -> Unit,
    viewModel: WorkoutLogViewModel = koinViewModel(
        key = "workout-log-$workoutId",
    ) { parametersOf(workoutId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    val haptics = LocalHapticFeedback.current
    var prTick by remember { mutableIntStateOf(0) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            WorkoutLogEffect.SetLogged -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            WorkoutLogEffect.PersonalRecord -> {
                prTick++
                toast.show(getString(Res.string.workout_pr_toast))
            }
            is WorkoutLogEffect.Finished -> {
                toast.show(getString(if (effect.kept) Res.string.workout_finished else Res.string.workout_dropped))
                onDone()
            }
            WorkoutLogEffect.NewExercise -> onNewExercise()
            WorkoutLogEffect.Back -> onDone()
        }
    }
    // Finished or deleted somewhere else: there is nothing to log into.
    if (state.gone) LaunchedEffect(Unit) { onDone() }
    // A buzz when the rest is over, if the screen is still open.
    val restUntil = state.restUntil
    if (restUntil != null) {
        LaunchedEffect(restUntil) {
            val left = restUntil - Clock.System.now()
            if (left.isPositive()) {
                delay(left)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
    WorkoutLogScreen(state, viewModel::onIntent, prTick = prTick)
}

/** Suggestions for a first workout, so starting takes one tap instead of typing. */
private val suggestions: List<Pair<StringResource, ExerciseType>> = listOf(
    Res.string.workout_suggest_bench to ExerciseType.Weight,
    Res.string.workout_suggest_squat to ExerciseType.Weight,
    Res.string.workout_suggest_deadlift to ExerciseType.Weight,
    Res.string.workout_suggest_press to ExerciseType.Weight,
    Res.string.workout_suggest_row to ExerciseType.Weight,
    Res.string.workout_suggest_pullup to ExerciseType.Reps,
    Res.string.workout_suggest_pushup to ExerciseType.Reps,
    Res.string.workout_suggest_plank to ExerciseType.Time,
)

@Composable
fun WorkoutLogScreen(
    state: WorkoutLogState,
    onIntent: (WorkoutLogIntent) -> Unit,
    modifier: Modifier = Modifier,
    prTick: Int = 0,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val now by rememberNow()
    val confetti = rememberDayloConfettiState()
    LaunchedEffect(prTick) {
        if (prTick > 0) confetti.celebrate()
    }
    Box(modifier.fillMaxSize().dayloConfetti(confetti)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { DayloTopBar(title = stringResource(Res.string.workout_log_title), onBack = { onIntent(WorkoutLogIntent.Back) }) }
            if (state.loading) {
                item { DayloLoadingCards(count = 3) }
                return@LazyColumn
            }
            if (state.gone) return@LazyColumn

            state.startedAt?.let { started ->
                item {
                    DayloText(
                        stringResource(Res.string.workout_open_started, timeOfDay(started)) + " · " + minutesText(started, now),
                        color = Daylo.colors.textMuted,
                    )
                }
            }

            state.restUntil?.let { until ->
                item { RestTile(secondsLeft = secondsLeft(until - now), onIntent = onIntent) }
            }

            if (state.lastLoggedWasPr) {
                item {
                    val prTilt = rememberDayloTiltState()
                    DayloChip(
                        text = stringResource(Res.string.workout_pr_badge),
                        color = Daylo.colors.amber,
                        modifier = Modifier
                            .dayloGlowBorder(DayloShapes.pill, listOf(Daylo.colors.amber, Daylo.colors.sage), enabled = true)
                            .dayloPop(state.prPopToggle, listOf(Daylo.colors.amber, Daylo.colors.sage))
                            .dayloFoil(prTilt, DayloFoilStyle.Glitter, enabled = true)
                            .dayloTextShine(enabled = true),
                    )
                }
            }

            item { DayloSectionLabel(stringResource(Res.string.workout_pick)) }
            item {
                if (state.exercises.isEmpty()) {
                    Suggestions(onIntent)
                } else {
                    ExerciseChips(state.exercises, state.selectedId, onIntent)
                }
            }

            state.selected?.let { exercise -> item { SetCard(state, exercise, onIntent) } }

            item { DayloSectionLabel(stringResource(Res.string.workout_this_workout)) }
            if (state.groups.isEmpty()) {
                item { DayloText(stringResource(Res.string.workout_no_sets), color = Daylo.colors.textMuted) }
            }
            items(state.groups, key = { it.exercise.id }) { group -> SetGroupCard(group, onDelete = { onIntent(WorkoutLogIntent.DeleteSet(it)) }) }

            item { FinishButton(state.confirmFinish, onIntent) }
        }
    }
}

@Composable
private fun RestTile(secondsLeft: Int, onIntent: (WorkoutLogIntent) -> Unit) {
    val numbers = LocalDayloNumbers.current
    val step = numbers(WorkoutRules.REST_STEP.toLong())
    DayloTile(
        color = DayloSection.Workout.accent(),
        modifier = Modifier.dayloPulse(enabled = secondsLeft <= 0),
    ) {
        DayloText(stringResource(Res.string.workout_rest), style = Daylo.type.label, color = Daylo.colors.textMuted)
        if (secondsLeft <= 0) {
            DayloText(stringResource(Res.string.workout_rest_over), style = Daylo.type.title)
            DayloPillButton(
                text = stringResource(Res.string.workout_rest_close),
                onClick = { onIntent(WorkoutLogIntent.SkipRest) },
                color = Daylo.colors.surfaceAlt,
                compact = true,
                modifier = Modifier.padding(top = 8.dp),
            )
            return@DayloTile
        }
        DayloText(clockSeconds(secondsLeft), style = Daylo.type.display, maxLines = 1)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DayloIconButton(
                icon = DayloIcons.Minus,
                contentDescription = stringResource(Res.string.workout_rest_less, step),
                onClick = { onIntent(WorkoutLogIntent.RestShorter) },
                color = Daylo.colors.surfaceAlt,
            )
            DayloIconButton(
                icon = DayloIcons.Plus,
                contentDescription = stringResource(Res.string.workout_rest_more, step),
                onClick = { onIntent(WorkoutLogIntent.RestLonger) },
                color = Daylo.colors.surfaceAlt,
            )
            DayloPillButton(
                text = stringResource(Res.string.workout_rest_skip),
                onClick = { onIntent(WorkoutLogIntent.SkipRest) },
                color = Daylo.colors.surfaceAlt,
                compact = true,
            )
        }
    }
}

@Composable
private fun Suggestions(onIntent: (WorkoutLogIntent) -> Unit) {
    DayloCard {
        DayloText(stringResource(Res.string.workout_suggest_title))
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            suggestions.forEach { (name, type) ->
                val text = stringResource(name)
                DayloChoiceChip(
                    text = text,
                    selected = false,
                    onClick = { onIntent(WorkoutLogIntent.AddSuggested(text, type)) },
                    showDot = false,
                )
            }
        }
        DayloPillButton(
            text = stringResource(Res.string.workout_new_exercise),
            onClick = { onIntent(WorkoutLogIntent.NewExercise) },
            icon = DayloIcons.Plus,
            color = Daylo.colors.surfaceAlt,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
}

/** Most recently done first, so the next exercise is usually one tap away. */
@Composable
private fun ExerciseChips(exercises: List<Exercise>, selectedId: Long?, onIntent: (WorkoutLogIntent) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        exercises.forEach { exercise ->
            DayloChoiceChip(
                text = exercise.name,
                selected = exercise.id == selectedId,
                onClick = { onIntent(WorkoutLogIntent.Choose(exercise.id)) },
                color = DayloSection.Workout.color,
                showDot = false,
            )
        }
        DayloPillButton(
            text = stringResource(Res.string.workout_new_exercise),
            onClick = { onIntent(WorkoutLogIntent.NewExercise) },
            icon = DayloIcons.Plus,
            color = Daylo.colors.surfaceAlt,
            compact = true,
        )
    }
}

@Composable
private fun SetCard(state: WorkoutLogState, exercise: Exercise, onIntent: (WorkoutLogIntent) -> Unit) {
    val amount = state.amount
    val shockwave = rememberDayloShockwaveState()
    DayloCard(Modifier.dayloShockwave(shockwave)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayloText(exercise.name, style = Daylo.type.heading)
            val last = state.lastSet
            DayloText(
                when {
                    last == null -> stringResource(Res.string.workout_first_time)
                    state.sets.any { it.id == last.id } -> stringResource(Res.string.workout_last_set, amountText(exercise.type, last.amount))
                    else -> stringResource(Res.string.workout_last_time, amountText(exercise.type, last.amount))
                },
                style = Daylo.type.caption,
                color = Daylo.colors.textMuted,
            )
            when (exercise.type) {
                ExerciseType.Weight -> {
                    RepsStepper(amount.reps, onIntent)
                    WeightBox(state, onIntent)
                }
                ExerciseType.Reps -> RepsStepper(amount.reps, onIntent)
                ExerciseType.Time -> DayloStepper(
                    value = amount.seconds,
                    onValueChange = { onIntent(WorkoutLogIntent.Seconds(it)) },
                    valueText = secondsText(amount.seconds),
                    range = WorkoutRules.SECONDS,
                    step = WorkoutRules.SECONDS_STEP,
                    label = stringResource(Res.string.workout_time_label),
                )
            }
            val text = stringResource(if (state.isRepeat) Res.string.workout_repeat else Res.string.workout_log_set)
            val what = if (state.canLog) exercise.name + ", " + amountText(exercise.type, amount) else exercise.name
            DayloPillButton(
                text = text,
                onClick = {
                    shockwave.trigger()
                    onIntent(WorkoutLogIntent.Log)
                },
                enabled = state.canLog,
                color = DayloSection.Workout.color,
                icon = if (state.isRepeat) DayloIcons.Repeat else DayloIcons.Check,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "$text: $what" },
            )
        }
    }
}

@Composable
private fun RepsStepper(reps: Int, onIntent: (WorkoutLogIntent) -> Unit) {
    DayloStepper(
        value = reps,
        onValueChange = { onIntent(WorkoutLogIntent.Reps(it)) },
        valueText = LocalDayloNumbers.current(reps.toLong()),
        range = WorkoutRules.REPS,
        step = WorkoutRules.REPS_STEP,
        label = stringResource(Res.string.workout_reps_label),
    )
}

/** Type the weight, or step it by 2.5 kg. The box refills only when − or + is tapped or the exercise changes. */
@Composable
private fun WeightBox(state: WorkoutLogState, onIntent: (WorkoutLogIntent) -> Unit) {
    val language = LocalAppLocale.current
    val label = stringResource(Res.string.workout_weight_label)
    val box = remember(state.selectedId, state.amountVersion) { TextFieldState(KgInput.text(state.amount.weightGrams, language)) }
    LaunchedEffect(box) { snapshotFlow { KgInput.parse(box.text) }.collect { onIntent(WorkoutLogIntent.Weight(it)) } }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DayloText(label, style = Daylo.type.caption, color = Daylo.colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DayloIconButton(
                icon = DayloIcons.Minus,
                contentDescription = stringResource(Res.string.workout_weight_less, kgText(WorkoutRules.WEIGHT_STEP_GRAMS)),
                onClick = { onIntent(WorkoutLogIntent.WeightStep(up = false)) },
            )
            DayloTextField(
                state = box,
                placeholder = KgInput.text(20_000, language),
                modifier = Modifier.weight(1f).semantics { contentDescription = label },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                inputTransformation = InputTransformation.maxLengthTrim(8),
            )
            DayloIconButton(
                icon = DayloIcons.Plus,
                contentDescription = stringResource(Res.string.workout_weight_more, kgText(WorkoutRules.WEIGHT_STEP_GRAMS)),
                onClick = { onIntent(WorkoutLogIntent.WeightStep(up = true)) },
            )
        }
    }
}

@Composable
private fun SetGroupCard(group: SetGroup, onDelete: (Long) -> Unit) {
    val numbers = LocalDayloNumbers.current
    DayloCard {
        DayloText(group.exercise.name, style = Daylo.type.heading)
        group.sets.forEachIndexed { index, set ->
            val number = numbers((index + 1).toLong())
            DayloListRow(
                title = amountText(group.exercise.type, set.amount),
                subtitle = stringResource(Res.string.workout_set_number, number),
                trailing = {
                    DayloIconButton(
                        icon = DayloIcons.Close,
                        contentDescription = stringResource(Res.string.workout_delete_set, number, group.exercise.name),
                        onClick = { onDelete(set.id) },
                        color = Daylo.colors.surfaceAlt,
                    )
                },
                showDivider = index < group.sets.lastIndex,
            )
        }
    }
}

@Composable
private fun FinishButton(confirm: Boolean, onIntent: (WorkoutLogIntent) -> Unit) {
    if (!confirm) {
        DayloPillButton(
            text = stringResource(Res.string.workout_finish),
            onClick = { onIntent(WorkoutLogIntent.Finish) },
            icon = DayloIcons.Check,
            color = Daylo.colors.surfaceAlt,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    DayloCard {
        DayloText(stringResource(Res.string.workout_finish_confirm), style = Daylo.type.heading)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayloPillButton(
                text = stringResource(Res.string.workout_finish_yes),
                onClick = { onIntent(WorkoutLogIntent.ConfirmFinish) },
                color = DayloSection.Workout.color,
                modifier = Modifier.weight(1f),
            )
            DayloPillButton(
                text = stringResource(Res.string.workout_keep_going),
                onClick = { onIntent(WorkoutLogIntent.CancelFinish) },
                color = Daylo.colors.surfaceAlt,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Whole seconds left, rounded up: "1" shows for the last second, and "0" only once it's over. */
private fun secondsLeft(left: Duration): Int =
    if (left.isPositive()) ((left.inWholeMilliseconds + 999) / 1000).toInt() else 0
