package app.daylo.feature.rituals.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloAiOrb
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloRollingNumber
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloBreathing
import app.daylo.core.designsystem.component.dayloConfetti
import app.daylo.core.designsystem.component.dayloGlowBorder
import app.daylo.core.designsystem.component.dayloMeshGradient
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.dayloShockwave
import app.daylo.core.designsystem.component.rememberDayloConfettiState
import app.daylo.core.designsystem.component.rememberDayloShockwaveState
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.rememberDayloHaptics
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.rituals.domain.model.DailyTask
import app.daylo.feature.rituals.domain.model.HabitProgress
import app.daylo.feature.rituals.presentation.resources.Res
import app.daylo.feature.rituals.presentation.resources.rituals_focus_done_toast
import app.daylo.feature.rituals.presentation.resources.rituals_focus_label_hint
import app.daylo.feature.rituals.presentation.resources.rituals_focus_log_now
import app.daylo.feature.rituals.presentation.resources.rituals_focus_pause
import app.daylo.feature.rituals.presentation.resources.rituals_focus_preset
import app.daylo.feature.rituals.presentation.resources.rituals_focus_reset
import app.daylo.feature.rituals.presentation.resources.rituals_focus_start
import app.daylo.feature.rituals.presentation.resources.rituals_focus_title
import app.daylo.feature.rituals.presentation.resources.rituals_focus_today_week
import app.daylo.feature.rituals.presentation.resources.rituals_habits_add_hint
import app.daylo.feature.rituals.presentation.resources.rituals_habits_delete_cd
import app.daylo.feature.rituals.presentation.resources.rituals_habits_empty
import app.daylo.feature.rituals.presentation.resources.rituals_habits_met
import app.daylo.feature.rituals.presentation.resources.rituals_habits_progress
import app.daylo.feature.rituals.presentation.resources.rituals_habits_subtitle
import app.daylo.feature.rituals.presentation.resources.rituals_habits_target
import app.daylo.feature.rituals.presentation.resources.rituals_habits_title
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_add
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_add_hint
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_carry_action
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_carry_over
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_delete_cd
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_empty
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_overflow
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_progress
import app.daylo.feature.rituals.presentation.resources.rituals_tasks_title
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RitualsRoute(
    header: @Composable () -> Unit,
    viewModel: RitualsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    var focusDoneTick by remember { mutableIntStateOf(0) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RitualsEffect.FocusCompleted -> {
                focusDoneTick++
                toast.show(getString(Res.string.rituals_focus_done_toast))
            }
            RitualsEffect.TaskAdded -> Unit
            RitualsEffect.HabitAdded -> Unit
        }
    }
    RitualsScreen(state, viewModel::onIntent, header, focusDoneTick = focusDoneTick)
}

@Composable
fun RitualsScreen(
    state: RitualsState,
    onIntent: (RitualsIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    focusDoneTick: Int = 0,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val numbers = LocalDayloNumbers.current
    val haptics = rememberDayloHaptics()
    val confetti = rememberDayloConfettiState()
    LaunchedEffect(focusDoneTick) {
        if (focusDoneTick > 0) confetti.burst()
    }

    val taskField = rememberTextFieldState(state.newTaskTitle)
    LaunchedEffect(taskField) {
        snapshotFlow { taskField.text.toString() }.collect { onIntent(RitualsIntent.NewTaskTitleChanged(it)) }
    }
    LaunchedEffect(state.newTaskTitle) {
        if (state.newTaskTitle.isEmpty() && taskField.text.isNotEmpty()) taskField.setTextAndPlaceCursorAtEnd("")
    }

    val habitField = rememberTextFieldState(state.newHabitName)
    LaunchedEffect(habitField) {
        snapshotFlow { habitField.text.toString() }.collect { onIntent(RitualsIntent.NewHabitNameChanged(it)) }
    }
    LaunchedEffect(state.newHabitName) {
        if (state.newHabitName.isEmpty() && habitField.text.isNotEmpty()) habitField.setTextAndPlaceCursorAtEnd("")
    }

    val focusLabelField = rememberTextFieldState(state.focusLabel)
    LaunchedEffect(focusLabelField) {
        snapshotFlow { focusLabelField.text.toString() }.collect { onIntent(RitualsIntent.FocusLabelChanged(it)) }
    }
    LaunchedEffect(state.focusLabel) {
        if (state.focusLabel.isEmpty() && focusLabelField.text.isNotEmpty()) focusLabelField.setTextAndPlaceCursorAtEnd("")
    }

    Box(modifier.fillMaxSize().dayloConfetti(confetti)) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { header() }

        item {
            FocusTimerCard(
                state = state,
                labelField = focusLabelField,
                onIntent = onIntent,
            )
        }

        if (state.unfinishedYesterdayCount > 0) {
            item {
                DayloCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DayloText(
                            text = stringResource(Res.string.rituals_tasks_carry_over, numbers(state.unfinishedYesterdayCount.toLong())),
                            style = Daylo.type.body,
                            modifier = Modifier.weight(1f),
                        )
                        DayloPillButton(
                            text = stringResource(Res.string.rituals_tasks_carry_action),
                            onClick = {
                                haptics.confirm()
                                onIntent(RitualsIntent.CarryOverUnfinished)
                            },
                            color = Daylo.colors.amber,
                            compact = true,
                        )
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                DayloSectionLabel(stringResource(Res.string.rituals_tasks_title))
                if (state.topThreeTasks.isNotEmpty()) {
                    DayloChip(
                        text = stringResource(
                            Res.string.rituals_tasks_progress,
                            numbers(state.topThreeDoneCount.toLong()),
                            numbers(state.topThreeTasks.size.toLong()),
                        ),
                        color = Daylo.colors.sage,
                    )
                }
            }
        }

        item {
            DayloCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        DayloTextField(
                            state = taskField,
                            placeholder = stringResource(Res.string.rituals_tasks_add_hint),
                            modifier = Modifier.weight(1f),
                        )
                        DayloPillButton(
                            text = stringResource(Res.string.rituals_tasks_add),
                            onClick = {
                                haptics.tick()
                                onIntent(RitualsIntent.AddTask)
                            },
                            color = Daylo.colors.sage,
                            compact = true,
                        )
                    }
                    if (state.topThreeTasks.isEmpty()) {
                        DayloText(stringResource(Res.string.rituals_tasks_empty), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                    } else {
                        state.topThreeTasks.forEach { task ->
                            TaskRow(
                                task = task,
                                onToggle = {
                                    haptics.confirm()
                                    onIntent(RitualsIntent.ToggleTask(task.id, !task.done))
                                },
                                onDelete = { onIntent(RitualsIntent.DeleteTask(task.id)) },
                            )
                        }
                    }
                    if (state.overflowTasks.isNotEmpty()) {
                        DayloText(
                            stringResource(Res.string.rituals_tasks_overflow),
                            style = Daylo.type.label,
                            color = Daylo.colors.textMuted,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        state.overflowTasks.forEach { task ->
                            TaskRow(
                                task = task,
                                onToggle = {
                                    haptics.tick()
                                    onIntent(RitualsIntent.ToggleTask(task.id, !task.done))
                                },
                                onDelete = { onIntent(RitualsIntent.DeleteTask(task.id)) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DayloSectionLabel(stringResource(Res.string.rituals_habits_title))
                DayloText(stringResource(Res.string.rituals_habits_subtitle), style = Daylo.type.caption, color = Daylo.colors.textMuted)
            }
        }

        item {
            DayloCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        DayloTextField(
                            state = habitField,
                            placeholder = stringResource(Res.string.rituals_habits_add_hint),
                            modifier = Modifier.weight(1f),
                        )
                        DayloPillButton(
                            text = stringResource(Res.string.rituals_tasks_add),
                            onClick = {
                                haptics.tick()
                                onIntent(RitualsIntent.AddHabit)
                            },
                            color = Daylo.colors.iris,
                            compact = true,
                        )
                    }
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(3, 4, 5, 6, 7).forEach { target ->
                            DayloChoiceChip(
                                text = stringResource(Res.string.rituals_habits_target, numbers(target.toLong())),
                                selected = state.newHabitTarget == target,
                                onClick = { onIntent(RitualsIntent.NewHabitTargetChanged(target)) },
                            )
                        }
                    }
                    if (state.habits.isEmpty()) {
                        DayloText(stringResource(Res.string.rituals_habits_empty), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                    } else {
                        state.habits.forEach { progress ->
                            HabitRow(
                                progress = progress,
                                onToggleToday = {
                                    haptics.confirm()
                                    onIntent(RitualsIntent.ToggleHabitToday(progress.habit.id, !progress.doneToday))
                                },
                                onDelete = { onIntent(RitualsIntent.DeleteHabit(progress.habit.id)) },
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun FocusTimerCard(
    state: RitualsState,
    labelField: TextFieldState,
    onIntent: (RitualsIntent) -> Unit,
) {
    val numbers = LocalDayloNumbers.current
    val haptics = rememberDayloHaptics()
    val accent = Daylo.colors.iris
    val shockwave = rememberDayloShockwaveState()
    val minutes = (state.focusRemainingSeconds / 60).toLong()
    val seconds = (state.focusRemainingSeconds % 60).toLong()

    DayloTile(
        color = accent,
        modifier = Modifier
            .dayloShockwave(shockwave)
            .dayloGlowBorder(
                shape = DayloShapes.tile,
                colors = listOf(accent, Daylo.colors.cobalt, Daylo.colors.sage),
                enabled = state.focusRunning,
            )
            .dayloMeshGradient(
                colors = listOf(
                    Daylo.colors.surface,
                    accent.copy(alpha = if (Daylo.colors.isDark) 0.28f else 0.14f),
                    Daylo.colors.cobalt.copy(alpha = if (Daylo.colors.isDark) 0.22f else 0.10f),
                ),
                enabled = state.focusRunning,
            ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.focusRunning) {
                        DayloAiOrb(
                            colors = listOf(accent, Daylo.colors.cobalt, Daylo.colors.sage),
                            modifier = Modifier.size(18.dp).dayloBreathing(),
                            active = true,
                        )
                    }
                    DayloText(stringResource(Res.string.rituals_focus_title), style = Daylo.type.label, color = Daylo.colors.textMuted)
                }
                DayloChip(
                    text = stringResource(
                        Res.string.rituals_focus_today_week,
                        numbers(state.focusMinutesToday.toLong()),
                        numbers(state.focusMinutesThisWeek.toLong()),
                    ),
                    color = accent,
                )
            }

            val formatTwo: (Long) -> String = { v ->
                if (v < 10L) numbers(0L) + numbers(v) else numbers(v)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DayloRollingNumber(
                    value = minutes,
                    style = Daylo.type.display,
                    color = Daylo.colors.text,
                    format = formatTwo,
                )
                DayloText(":", style = Daylo.type.display, color = Daylo.colors.textMuted)
                DayloRollingNumber(
                    value = seconds,
                    style = Daylo.type.display,
                    color = Daylo.colors.text,
                    format = formatTwo,
                )
            }

            val total = (state.focusPresetMinutes * 60).coerceAtLeast(1)
            val progress = 1f - (state.focusRemainingSeconds.toFloat() / total.toFloat())
            DayloProgressBar(progress = progress, color = accent)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 50).forEach { preset ->
                    DayloChoiceChip(
                        text = stringResource(Res.string.rituals_focus_preset, numbers(preset.toLong())),
                        selected = state.focusPresetMinutes == preset,
                        onClick = { onIntent(RitualsIntent.SelectFocusPreset(preset)) },
                    )
                }
            }

            DayloTextField(
                state = labelField,
                placeholder = stringResource(Res.string.rituals_focus_label_hint),
            )

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DayloPillButton(
                    text = stringResource(if (state.focusRunning) Res.string.rituals_focus_pause else Res.string.rituals_focus_start),
                    onClick = {
                        haptics.confirm()
                        shockwave.trigger()
                        onIntent(RitualsIntent.ToggleFocusTimer)
                    },
                    color = accent,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayloPillButton(
                        text = stringResource(Res.string.rituals_focus_reset),
                        onClick = { onIntent(RitualsIntent.ResetFocusTimer) },
                        color = Daylo.colors.surfaceAlt,
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                    DayloPillButton(
                        text = stringResource(Res.string.rituals_focus_log_now),
                        onClick = {
                            haptics.confirm()
                            shockwave.trigger()
                            onIntent(RitualsIntent.CompleteFocusNow)
                        },
                        color = Daylo.colors.sage,
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskRow(
    task: DailyTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(24.dp)
                .dayloPop(task.done, listOf(Daylo.colors.sage, Daylo.colors.amber))
                .clip(CircleShape)
                .background(if (task.done) Daylo.colors.sage else Color.Transparent)
                .border(1.5.dp, if (task.done) Daylo.colors.sage else Daylo.colors.textMuted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (task.done) {
                DayloIcon(DayloIcons.Check, contentDescription = null, size = 14.dp, tint = DayloPalette.White)
            }
        }
        Column(Modifier.weight(1f)) {
            DayloText(
                text = task.title,
                style = Daylo.type.body,
                color = if (task.done) Daylo.colors.textMuted else Daylo.colors.text,
            )
            val anchor = task.anchorPrayer
            if (!anchor.isNullOrBlank()) {
                DayloText(text = anchor, style = Daylo.type.caption, color = Daylo.colors.amber)
            }
        }
        DayloIconButton(
            icon = DayloIcons.Close,
            contentDescription = stringResource(Res.string.rituals_tasks_delete_cd),
            onClick = onDelete,
        )
    }
}

@Composable
private fun HabitRow(
    progress: HabitProgress,
    onToggleToday: () -> Unit,
    onDelete: () -> Unit,
) {
    val numbers = LocalDayloNumbers.current
    val accent = Daylo.colors.iris
    Column(
        Modifier.fillMaxWidth()
            .clickable(onClick = onToggleToday)
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .dayloPop(progress.doneToday, listOf(accent, Daylo.colors.sage))
                    .clip(CircleShape)
                    .background(if (progress.doneToday) accent else Color.Transparent)
                    .border(1.5.dp, if (progress.doneToday) accent else Daylo.colors.textMuted, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (progress.doneToday) {
                    DayloIcon(DayloIcons.Check, contentDescription = null, size = 14.dp, tint = DayloPalette.White)
                }
            }
            Column(Modifier.weight(1f)) {
                DayloText(progress.habit.name, style = Daylo.type.heading)
                DayloText(
                    text = if (progress.targetMet) {
                        stringResource(Res.string.rituals_habits_met)
                    } else {
                        stringResource(
                            Res.string.rituals_habits_progress,
                            numbers(progress.doneThisWeek.toLong()),
                            numbers(progress.habit.weeklyTarget.toLong()),
                        )
                    },
                    style = Daylo.type.caption,
                    color = if (progress.targetMet) Daylo.colors.sage else Daylo.colors.textMuted,
                )
            }
            DayloIconButton(
                icon = DayloIcons.Close,
                contentDescription = stringResource(Res.string.rituals_habits_delete_cd),
                onClick = onDelete,
            )
        }
        Row(Modifier.padding(start = 34.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            progress.weekDays.forEach { day ->
                val done = day in progress.doneDates
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (done) accent else Daylo.colors.surfaceAlt)
                        .border(1.dp, if (done) accent else Daylo.colors.line, CircleShape),
                )
            }
        }
    }
}
