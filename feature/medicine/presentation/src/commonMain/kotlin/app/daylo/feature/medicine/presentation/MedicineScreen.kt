package app.daylo.feature.medicine.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloConfetti
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.rememberDayloConfettiState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.onAccentColor
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.medicine.domain.model.DoseState
import app.daylo.feature.medicine.presentation.resources.Res
import app.daylo.feature.medicine.presentation.resources.medicine_add
import app.daylo.feature.medicine.presentation.resources.medicine_day_none
import app.daylo.feature.medicine.presentation.resources.medicine_day_summary
import app.daylo.feature.medicine.presentation.resources.medicine_dose_line
import app.daylo.feature.medicine.presentation.resources.medicine_empty_body
import app.daylo.feature.medicine.presentation.resources.medicine_empty_title
import app.daylo.feature.medicine.presentation.resources.medicine_list_title
import app.daylo.feature.medicine.presentation.resources.medicine_no_doses_today
import app.daylo.feature.medicine.presentation.resources.medicine_notifications_off_body
import app.daylo.feature.medicine.presentation.resources.medicine_notifications_off_title
import app.daylo.feature.medicine.presentation.resources.medicine_refill_soon
import app.daylo.feature.medicine.presentation.resources.medicine_skip_label
import app.daylo.feature.medicine.presentation.resources.medicine_stock_left
import app.daylo.feature.medicine.presentation.resources.medicine_strong_alert_badge
import app.daylo.feature.medicine.presentation.resources.medicine_take
import app.daylo.feature.medicine.presentation.resources.medicine_take_label
import app.daylo.feature.medicine.presentation.resources.medicine_taken_toast
import app.daylo.feature.medicine.presentation.resources.medicine_this_week
import app.daylo.feature.medicine.presentation.resources.medicine_today
import app.daylo.feature.medicine.presentation.resources.medicine_turn_on
import app.daylo.feature.medicine.presentation.resources.medicine_undo
import app.daylo.feature.medicine.presentation.resources.medicine_undo_label
import app.daylo.feature.medicine.presentation.resources.medicine_week_count
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * The Medicine part of the Health tab. [header] is drawn at the top of the list
 * (the Health tab puts its title and Medicine / Water switch there).
 */
@Composable
fun MedicineRoute(
    header: @Composable () -> Unit,
    onOpenMedicine: (Long) -> Unit,
    onAddMedicine: () -> Unit,
    viewModel: MedicineViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(MedicineIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MedicineEffect.Open -> onOpenMedicine(effect.medicineId)
            MedicineEffect.Add -> onAddMedicine()
            is MedicineEffect.Taken -> toast.show(getString(Res.string.medicine_taken_toast, effect.name))
        }
    }
    MedicineScreen(state, viewModel::onIntent, header)
}

@Composable
fun MedicineScreen(
    state: MedicineState,
    onIntent: (MedicineIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val confetti = rememberDayloConfettiState()
    val allTaken = state.doses.isNotEmpty() && state.doses.all { it.state == DoseState.Taken || it.state == DoseState.Skipped }
    var wasAllTaken by remember { mutableStateOf(allTaken) }
    LaunchedEffect(allTaken, state.loading) {
        if (!state.loading && allTaken && !wasAllTaken) confetti.celebrate()
        wasAllTaken = allTaken
    }
    Box(modifier.fillMaxSize().dayloConfetti(confetti)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { header() }
            if (state.notificationsOff && state.medicines.isNotEmpty()) {
                item { NotificationsOffCard(onTurnOn = { onIntent(MedicineIntent.TurnOnNotifications) }) }
            }
            when {
                state.loading -> item { DayloLoadingCards(count = 3) }
                state.medicines.isEmpty() -> item {
                    DayloCard {
                        DayloEmptyState(
                            icon = DayloIcons.Pill,
                            color = DayloSection.Medicine.color,
                            title = stringResource(Res.string.medicine_empty_title),
                            body = stringResource(Res.string.medicine_empty_body),
                            actionText = stringResource(Res.string.medicine_add),
                            onAction = { onIntent(MedicineIntent.Add) },
                        )
                    }
                }
                else -> {
                    item { DayloSectionLabel(stringResource(Res.string.medicine_today)) }
                    item { TodayCard(state.doses, onIntent) }
                    item { DayloSectionLabel(stringResource(Res.string.medicine_this_week)) }
                    item { WeekCard(state) }
                    item { DayloSectionLabel(stringResource(Res.string.medicine_list_title)) }
                    item { MedicinesCard(state.medicines, onIntent) }
                    item {
                        DayloPillButton(
                            text = stringResource(Res.string.medicine_add),
                            onClick = { onIntent(MedicineIntent.Add) },
                            icon = DayloIcons.Plus,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsOffCard(onTurnOn: () -> Unit) {
    DayloCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DayloIconSquare(DayloIcons.Clock, DayloPalette.Yellow)
            Column(Modifier.weight(1f)) {
                DayloText(stringResource(Res.string.medicine_notifications_off_title), style = Daylo.type.heading)
                DayloText(stringResource(Res.string.medicine_notifications_off_body), color = Daylo.colors.textMuted)
            }
        }
        DayloPillButton(
            text = stringResource(Res.string.medicine_turn_on),
            onClick = onTurnOn,
            color = DayloPalette.Yellow,
            compact = true,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun TodayCard(doses: List<DoseItem>, onIntent: (MedicineIntent) -> Unit) {
    DayloCard {
        if (doses.isEmpty()) {
            DayloText(
                stringResource(Res.string.medicine_no_doses_today),
                color = Daylo.colors.textMuted,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        doses.forEachIndexed { index, dose ->
            val subtitle = listOfNotNull(dose.time.text(), dose.dose.ifBlank { null }, dose.state.label())
                .joinToString(" · ")
            DayloListRow(
                title = dose.name,
                subtitle = subtitle,
                showDivider = index > 0,
                leading = { DoseMark(dose.state) },
                trailing = {
                    when (dose.state) {
                        DoseState.Taken, DoseState.Skipped -> TextAction(
                            text = stringResource(Res.string.medicine_undo),
                            description = stringResource(Res.string.medicine_undo_label, dose.name),
                            onClick = { onIntent(MedicineIntent.Undo(dose.medicineId, dose.time)) },
                        )
                        else -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            DayloIconButton(
                                icon = DayloIcons.Close,
                                contentDescription = stringResource(Res.string.medicine_skip_label, dose.name),
                                onClick = { onIntent(MedicineIntent.Skip(dose.medicineId, dose.time)) },
                                color = Daylo.colors.surfaceAlt,
                            )
                            val takeLabel = stringResource(Res.string.medicine_take_label, dose.name)
                            var popToggle by remember { mutableStateOf(false) }
                            DayloPillButton(
                                text = stringResource(Res.string.medicine_take),
                                onClick = {
                                    popToggle = !popToggle
                                    onIntent(MedicineIntent.Take(dose.medicineId, dose.time))
                                },
                                color = DayloSection.Medicine.color,
                                compact = true,
                                // Screen readers hear "Take Vitamin D", not just "Take".
                                modifier = Modifier
                                    .dayloPop(popToggle, listOf(DayloSection.Medicine.color, Daylo.colors.sage))
                                    .semantics { contentDescription = takeLabel },
                            )
                        }
                    }
                },
            )
        }
    }
}

/** The round mark at the start of a dose row. */
@Composable
private fun DoseMark(state: DoseState) {
    val (background, icon) = when (state) {
        DoseState.Taken -> DayloSection.Medicine.color to DayloIcons.Check
        DoseState.Skipped -> Daylo.colors.surfaceAlt to DayloIcons.Close
        DoseState.Missed -> DayloPalette.Coral to DayloIcons.Close
        DoseState.Due -> DayloPalette.Yellow to DayloIcons.Pill
        DoseState.Upcoming -> Daylo.colors.surfaceAlt to DayloIcons.Pill
    }
    Box(
        Modifier.size(44.dp).clip(DayloShapes.square).background(background),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (background == Daylo.colors.surfaceAlt) Daylo.colors.text else background.onAccentColor()
        DayloIcon(icon, contentDescription = null, tint = tint)
    }
}

@Composable
private fun WeekCard(state: MedicineState) {
    val numbers = LocalDayloNumbers.current
    DayloCard {
        DayloText(
            stringResource(Res.string.medicine_week_count, numbers(state.weekTaken.toLong()), numbers(state.weekPlanned.toLong())),
            style = Daylo.type.heading,
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            state.week.forEach { day -> WeekDayMark(day) }
        }
    }
}

@Composable
private fun WeekDayMark(day: WeekDay) {
    val numbers = LocalDayloNumbers.current
    val taken = day.states.count { it == DoseState.Taken }
    val dayName = stringResource(day.date.dayOfWeek.full())
    val description = if (day.states.isEmpty()) {
        stringResource(Res.string.medicine_day_none, dayName)
    } else {
        stringResource(Res.string.medicine_day_summary, dayName, numbers(taken.toLong()), numbers(day.states.size.toLong()))
    }
    val done = day.states.isNotEmpty() && day.states.all { it == DoseState.Taken || it == DoseState.Skipped }
    val missed = day.states.any { it == DoseState.Missed }
    val background = when {
        day.states.isEmpty() -> Daylo.colors.background
        done -> DayloSection.Medicine.color
        missed -> DayloPalette.Coral
        else -> Daylo.colors.surfaceAlt
    }
    Column(
        Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DayloText(
            stringResource(day.date.dayOfWeek.narrow()),
            style = Daylo.type.caption,
            color = if (day.isToday) Daylo.colors.text else Daylo.colors.textMuted,
        )
        Box(
            Modifier
                .size(36.dp)
                .clip(DayloShapes.pill)
                .background(background)
                .then(if (day.isToday) Modifier.border(2.dp, Daylo.colors.text, DayloShapes.pill) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            when {
                done -> DayloIcon(DayloIcons.Check, contentDescription = null, tint = background.onAccentColor(), size = 18.dp)
                day.states.isNotEmpty() -> DayloText(
                    numbers(taken.toLong()),
                    style = Daylo.type.caption,
                    color = if (missed) background.onAccentColor() else Daylo.colors.text,
                )
            }
        }
    }
}

@Composable
private fun MedicinesCard(medicines: List<MedicineItem>, onIntent: (MedicineIntent) -> Unit) {
    val numbers = LocalDayloNumbers.current
    DayloCard {
        medicines.forEachIndexed { index, medicine ->
            val schedule = stringResource(Res.string.medicine_dose_line, medicine.times.text(), medicine.days.text())
            DayloListRow(
                title = medicine.name,
                subtitle = listOfNotNull(medicine.dose.ifBlank { null }, schedule).joinToString(" · "),
                showDivider = index > 0,
                leading = {
                    DayloIconSquare(
                        if (medicine.strongAlert) DayloIcons.Alarm else DayloIcons.Pill,
                        if (medicine.strongAlert) DayloPalette.Yellow else DayloSection.Medicine.color,
                    )
                },
                trailing = {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        medicine.stock?.let {
                            DayloText(
                                stringResource(Res.string.medicine_stock_left, numbers(it.toLong())),
                                style = Daylo.type.caption,
                                color = Daylo.colors.textMuted,
                            )
                        }
                        if (medicine.needsRefill) DayloChip(stringResource(Res.string.medicine_refill_soon), DayloPalette.Yellow)
                        if (medicine.strongAlert) DayloChip(stringResource(Res.string.medicine_strong_alert_badge), DayloPalette.Yellow)
                    }
                },
                onClick = { onIntent(MedicineIntent.Open(medicine.id)) },
            )
        }
    }
}
