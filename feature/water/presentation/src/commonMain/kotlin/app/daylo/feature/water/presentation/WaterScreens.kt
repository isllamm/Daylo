package app.daylo.feature.water.presentation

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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressRing
import app.daylo.core.designsystem.component.DayloRollingNumber
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloStepper
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTimeField
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloConfetti
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.dayloShockwave
import app.daylo.core.designsystem.component.dayloTextShine
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.designsystem.component.rememberDayloConfettiState
import app.daylo.core.designsystem.component.rememberDayloShockwaveState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.water.domain.rules.WaterAmounts
import app.daylo.feature.water.domain.model.WaterSettings
import app.daylo.feature.water.presentation.resources.Res
import app.daylo.feature.water.presentation.resources.water_add_glass
import app.daylo.feature.water.presentation.resources.water_add_label
import app.daylo.feature.water.presentation.resources.water_added_toast
import app.daylo.feature.water.presentation.resources.water_every
import app.daylo.feature.water.presentation.resources.water_from
import app.daylo.feature.water.presentation.resources.water_goal
import app.daylo.feature.water.presentation.resources.water_goal_reached
import app.daylo.feature.water.presentation.resources.water_hours
import app.daylo.feature.water.presentation.resources.water_hours_minutes
import app.daylo.feature.water.presentation.resources.water_left
import app.daylo.feature.water.presentation.resources.water_minutes
import app.daylo.feature.water.presentation.resources.water_ml
import app.daylo.feature.water.presentation.resources.water_no_entries
import app.daylo.feature.water.presentation.resources.water_notifications_needed
import app.daylo.feature.water.presentation.resources.water_of_goal
import app.daylo.feature.water.presentation.resources.water_progress
import app.daylo.feature.water.presentation.resources.water_reminders
import app.daylo.feature.water.presentation.resources.water_reminders_hint
import app.daylo.feature.water.presentation.resources.water_reminders_off
import app.daylo.feature.water.presentation.resources.water_reminders_rule
import app.daylo.feature.water.presentation.resources.water_reminders_switch
import app.daylo.feature.water.presentation.resources.water_remove_label
import app.daylo.feature.water.presentation.resources.water_settings
import app.daylo.feature.water.presentation.resources.water_settings_title
import app.daylo.feature.water.presentation.resources.water_today_log
import app.daylo.feature.water.presentation.resources.water_until
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** The Water part of the Health tab. [header] is drawn at the top of the list. */
@Composable
fun WaterRoute(
    header: @Composable () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: WaterViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    val numbers = LocalDayloNumbers.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(WaterIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            WaterEffect.OpenSettings -> onOpenSettings()
            is WaterEffect.Added -> toast.show(getString(Res.string.water_added_toast, numbers(effect.amountMl.toLong())))
        }
    }
    WaterScreen(state, viewModel::onIntent, header)
}

@Composable
fun WaterScreen(
    state: WaterState,
    onIntent: (WaterIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val confetti = rememberDayloConfettiState()
    val shockwave = rememberDayloShockwaveState()
    var popToggle by remember { mutableStateOf(false) }
    val goalMet = state.goalMl > 0 && state.totalMl >= state.goalMl
    var wasMet by remember { mutableStateOf(goalMet) }
    LaunchedEffect(goalMet, state.loading) {
        if (!state.loading && goalMet && !wasMet) confetti.celebrate()
        wasMet = goalMet
    }

    Box(modifier.fillMaxSize().dayloConfetti(confetti)) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { header() }
        if (state.loading) {
            item { DayloLoadingCards(count = 3) }
            return@LazyColumn
        }

        item {
            DayloCard(Modifier.dayloShockwave(shockwave)) {
                val progressText = stringResource(
                    Res.string.water_progress,
                    numbers(state.totalMl.toLong()),
                    numbers(state.goalMl.toLong()),
                )
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DayloProgressRing(
                        progress = state.progress,
                        color = DayloSection.Water.color,
                        size = 168.dp,
                        stroke = 16.dp,
                        modifier = Modifier.semantics { contentDescription = progressText },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            DayloRollingNumber(
                                value = state.totalMl.toLong(),
                                style = Daylo.type.title,
                                color = Daylo.colors.text,
                                format = { numbers(it) },
                            )
                            DayloText(
                                stringResource(Res.string.water_of_goal, numbers(state.goalMl.toLong())),
                                style = Daylo.type.caption,
                                color = Daylo.colors.textMuted,
                            )
                        }
                    }
                    val left = state.goalMl - state.totalMl
                    DayloText(
                        if (left <= 0) {
                            stringResource(Res.string.water_goal_reached)
                        } else {
                            stringResource(Res.string.water_left, numbers(left.toLong()))
                        },
                        style = Daylo.type.heading,
                        modifier = Modifier.dayloTextShine(enabled = left <= 0),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(WaterAmounts.GLASS, WaterAmounts.BOTTLE).forEach { amount ->
                            val label = stringResource(Res.string.water_add_label, numbers(amount.toLong()))
                            DayloPillButton(
                                text = stringResource(Res.string.water_add_glass, numbers(amount.toLong())),
                                onClick = {
                                    shockwave.trigger()
                                    popToggle = !popToggle
                                    onIntent(WaterIntent.Add(amount))
                                },
                                color = DayloSection.Water.color,
                                modifier = Modifier
                                    .weight(1f)
                                    .dayloPop(popToggle, listOf(DayloSection.Water.color, Daylo.colors.sage))
                                    .semantics { contentDescription = label },
                            )
                        }
                    }
                }
            }
        }

        item {
            DayloCard(onClick = { onIntent(WaterIntent.OpenSettings) }) {
                DayloListRow(
                    title = stringResource(Res.string.water_settings),
                    subtitle = state.settings.ruleText(),
                    leading = { DayloIconSquare(DayloIcons.Clock, DayloSection.Water.color) },
                    trailing = { DayloIcon(DayloIcons.Chevron, contentDescription = null, tint = Daylo.colors.textMuted) },
                )
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.water_today_log)) }
        item {
            DayloCard {
                if (state.entries.isEmpty()) {
                    DayloText(
                        stringResource(Res.string.water_no_entries),
                        color = Daylo.colors.textMuted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
                state.entries.forEachIndexed { index, entry ->
                    val time = dayloTimeText(entry.time.hour, entry.time.minute)
                    DayloListRow(
                        title = stringResource(Res.string.water_ml, numbers(entry.amountMl.toLong())),
                        subtitle = time,
                        showDivider = index > 0,
                        leading = { DayloIconSquare(DayloIcons.Drop, DayloSection.Water.color) },
                        trailing = {
                            DayloIconButton(
                                icon = DayloIcons.Close,
                                contentDescription = stringResource(Res.string.water_remove_label, numbers(entry.amountMl.toLong()), time),
                                onClick = { onIntent(WaterIntent.Remove(entry.id)) },
                                color = Daylo.colors.surfaceAlt,
                            )
                        },
                    )
                }
            }
        }
    }
    }
}

/** "Reminders every 2 h, 8:00 AM to 10:00 PM" or "Reminders are off". */
@Composable
private fun WaterSettings.ruleText(): String =
    if (!remindersOn) {
        stringResource(Res.string.water_reminders_off)
    } else {
        stringResource(
            Res.string.water_reminders_rule,
            intervalText(everyMinutes),
            dayloTimeText(from.hour, from.minute),
            dayloTimeText(until.hour, until.minute),
        )
    }

@Composable
private fun intervalText(minutes: Int): String {
    val numbers = LocalDayloNumbers.current
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> stringResource(Res.string.water_minutes, numbers(rest.toLong()))
        rest == 0 -> stringResource(Res.string.water_hours, numbers(hours.toLong()))
        else -> stringResource(Res.string.water_hours_minutes, numbers(hours.toLong()), numbers(rest.toLong()))
    }
}

@Composable
fun WaterSettingsRoute(
    onBack: () -> Unit,
    viewModel: WaterSettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            WaterSettingsEffect.Back -> onBack()
        }
    }
    WaterSettingsScreen(state, viewModel::onIntent)
}

@Composable
fun WaterSettingsScreen(
    state: WaterSettingsState,
    onIntent: (WaterSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = LocalDayloNumbers.current
    val settings = state.settings
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { DayloTopBar(stringResource(Res.string.water_settings_title), onBack = { onIntent(WaterSettingsIntent.Back) }) }
        if (state.loading) return@LazyColumn

        item { DayloSectionLabel(stringResource(Res.string.water_goal)) }
        item {
            DayloStepper(
                value = settings.goalMl,
                onValueChange = { onIntent(WaterSettingsIntent.Goal(it)) },
                valueText = stringResource(Res.string.water_ml, numbers(settings.goalMl.toLong())),
                range = WaterSettings.GOAL_RANGE,
                step = WaterSettings.GOAL_STEP,
                label = stringResource(Res.string.water_goal),
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.water_reminders)) }
        item {
            DayloCard {
                DayloSwitchRow(
                    title = stringResource(Res.string.water_reminders_switch),
                    subtitle = stringResource(Res.string.water_reminders_hint),
                    checked = settings.remindersOn,
                    onCheckedChange = { onIntent(WaterSettingsIntent.Reminders(it)) },
                    color = DayloSection.Water.color,
                )
                if (settings.remindersOn && state.notificationsBlocked) {
                    DayloText(
                        stringResource(Res.string.water_notifications_needed),
                        style = Daylo.type.caption,
                        color = DayloPalette.Coral,
                    )
                }
            }
        }
        if (settings.remindersOn) {
            item { DayloSectionLabel(stringResource(Res.string.water_every)) }
            item {
                DayloSegments(
                    options = WaterSettings.INTERVALS,
                    selected = settings.everyMinutes,
                    onSelect = { onIntent(WaterSettingsIntent.Every(it)) },
                    label = { intervalText(it) },
                )
            }
            item {
                TimeRow(
                    label = stringResource(Res.string.water_from),
                    time = settings.from,
                    expanded = state.expandedTime == WaterTime.From,
                    onExpand = { onIntent(WaterSettingsIntent.Expand(if (it) WaterTime.From else null)) },
                    onChange = { onIntent(WaterSettingsIntent.From(it)) },
                )
            }
            item {
                TimeRow(
                    label = stringResource(Res.string.water_until),
                    time = settings.until,
                    expanded = state.expandedTime == WaterTime.Until,
                    onExpand = { onIntent(WaterSettingsIntent.Expand(if (it) WaterTime.Until else null)) },
                    onChange = { onIntent(WaterSettingsIntent.Until(it)) },
                )
            }
        }
    }
}

@Composable
private fun TimeRow(label: String, time: LocalTime, expanded: Boolean, onExpand: (Boolean) -> Unit, onChange: (LocalTime) -> Unit) {
    DayloTimeField(
        hour = time.hour,
        minute = time.minute,
        onTimeChange = { hour, minute -> onChange(LocalTime(hour, minute)) },
        expanded = expanded,
        onExpandedChange = onExpand,
        label = label,
    )
}
