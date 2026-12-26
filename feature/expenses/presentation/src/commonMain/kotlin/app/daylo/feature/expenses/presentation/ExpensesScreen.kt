package app.daylo.feature.expenses.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.Money
import app.daylo.core.designsystem.component.DayloAmountField
import app.daylo.core.designsystem.component.DayloBarChart
import app.daylo.core.designsystem.component.DayloBarPart
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloFoilStyle
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloRollingNumber
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloStackedBar
import app.daylo.core.designsystem.component.DayloStepper
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.DayloVelocityChart
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloDisintegrate
import app.daylo.core.designsystem.component.dayloFoil
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.component.dayloShockwave
import app.daylo.core.designsystem.component.dayloTilt
import app.daylo.core.designsystem.component.rememberDayloShockwaveState
import app.daylo.core.designsystem.component.rememberDayloTiltState
import kotlinx.coroutines.launch
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.MoneyInput
import app.daylo.core.ui.currencySymbol
import app.daylo.core.ui.monthYear
import app.daylo.core.ui.moneyText
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.expenses.domain.model.CapturedTransaction
import app.daylo.feature.expenses.domain.model.MonthSummary
import app.daylo.feature.expenses.domain.model.SafeToSpendSummary
import app.daylo.feature.expenses.domain.rules.MonthMath
import app.daylo.feature.expenses.domain.rules.SafeToSpendCalculator
import app.daylo.feature.expenses.presentation.resources.Res
import app.daylo.feature.expenses.presentation.resources.expenses_add
import app.daylo.feature.expenses.presentation.resources.expenses_auto_capture_confirm
import app.daylo.feature.expenses.presentation.resources.expenses_auto_capture_confirmed
import app.daylo.feature.expenses.presentation.resources.expenses_auto_capture_ignore
import app.daylo.feature.expenses.presentation.resources.expenses_auto_capture_inbox
import app.daylo.feature.expenses.presentation.resources.expenses_paste_action
import app.daylo.feature.expenses.presentation.resources.expenses_paste_body
import app.daylo.feature.expenses.presentation.resources.expenses_paste_captured
import app.daylo.feature.expenses.presentation.resources.expenses_paste_hint
import app.daylo.feature.expenses.presentation.resources.expenses_paste_not_found
import app.daylo.feature.expenses.presentation.resources.expenses_paste_title
import app.daylo.feature.expenses.presentation.resources.expenses_budget_cycle_day
import app.daylo.feature.expenses.presentation.resources.expenses_budget_edit
import app.daylo.feature.expenses.presentation.resources.expenses_budget_monthly
import app.daylo.feature.expenses.presentation.resources.expenses_budget_save
import app.daylo.feature.expenses.presentation.resources.expenses_budget_saved
import app.daylo.feature.expenses.presentation.resources.expenses_budget_set_cta
import app.daylo.feature.expenses.presentation.resources.expenses_by_category
import app.daylo.feature.expenses.presentation.resources.expenses_by_day
import app.daylo.feature.expenses.presentation.resources.expenses_chart_description
import app.daylo.feature.expenses.presentation.resources.expenses_cycle_day
import app.daylo.feature.expenses.presentation.resources.expenses_empty_body
import app.daylo.feature.expenses.presentation.resources.expenses_empty_title
import app.daylo.feature.expenses.presentation.resources.expenses_from_bill
import app.daylo.feature.expenses.presentation.resources.expenses_next_month
import app.daylo.feature.expenses.presentation.resources.expenses_pace_ahead
import app.daylo.feature.expenses.presentation.resources.expenses_pace_on_track
import app.daylo.feature.expenses.presentation.resources.expenses_percent_sign
import app.daylo.feature.expenses.presentation.resources.expenses_previous_month
import app.daylo.feature.expenses.presentation.resources.expenses_safe_today
import app.daylo.feature.expenses.presentation.resources.expenses_spent_in
import app.daylo.feature.expenses.presentation.resources.expenses_velocity_desc
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The Expenses part of the Wealth (Money) tab. [header] is drawn at the top of the list. */
@Composable
fun ExpensesRoute(
    header: @Composable () -> Unit,
    onAddExpense: () -> Unit,
    onOpenExpense: (Long) -> Unit,
    viewModel: ExpensesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    var shakeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(ExpensesIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ExpensesEffect.Add -> onAddExpense()
            is ExpensesEffect.Open -> onOpenExpense(effect.expenseId)
            ExpensesEffect.BudgetSaved -> toast.show(getString(Res.string.expenses_budget_saved))
            ExpensesEffect.CaptureConfirmed -> toast.show(getString(Res.string.expenses_auto_capture_confirmed))
            ExpensesEffect.MessageCaptured -> toast.show(getString(Res.string.expenses_paste_captured))
            ExpensesEffect.MessageNotRecognized -> {
                shakeTick++
                toast.show(getString(Res.string.expenses_paste_not_found))
            }
        }
    }
    ExpensesScreen(state, viewModel::onIntent, header, pasteShakeTick = shakeTick)
}

@Composable
fun ExpensesScreen(
    state: ExpensesState,
    onIntent: (ExpensesIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    pasteShakeTick: Int = 0,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val summary = state.summary
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { header() }
        item { MonthSwitcher(state, onIntent) }
        if (state.loading || summary == null) {
            item { DayloLoadingCards(count = 3) }
            return@LazyColumn
        }

        item {
            val safe = state.safeToSpend
            if (state.isCurrentMonth && safe != null) {
                SafeToSpendTile(safe, onEdit = { onIntent(ExpensesIntent.ToggleBudgetEditor) })
            } else {
                TotalTile(summary, showBudgetCta = state.isCurrentMonth && safe == null, onSetBudget = { onIntent(ExpensesIntent.ToggleBudgetEditor) })
            }
        }

        if (state.budgetEditorOpen) {
            item { BudgetEditorCard(state, onIntent) }
        }

        if (state.pendingCaptures.isNotEmpty()) {
            item { PendingCapturesCard(state.pendingCaptures, onIntent) }
        }

        if (state.isCurrentMonth) {
            item { PasteBankAlertCard(state, onIntent, shakeTick = pasteShakeTick) }
        }

        if (summary.days.isEmpty()) {
            item {
                DayloCard {
                    DayloEmptyState(
                        icon = DayloIcons.Money,
                        color = DayloSection.Expenses.accent(),
                        title = stringResource(Res.string.expenses_empty_title),
                        body = stringResource(Res.string.expenses_empty_body),
                        actionText = stringResource(Res.string.expenses_add),
                        onAction = { onIntent(ExpensesIntent.Add) },
                    )
                }
            }
            return@LazyColumn
        }
        item { AddButton(onIntent) }
        item { DayloSectionLabel(stringResource(Res.string.expenses_by_category)) }
        item { CategoryCard(summary, state) }
        item { DayloSectionLabel(stringResource(Res.string.expenses_by_day)) }
        item { DayChartCard(summary, state) }
        items(summary.days, key = { it.date.toEpochDays() }) { day ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    DayloSectionLabel(dayLabel(day.date, state.today), Modifier.weight(1f))
                    DayloText(moneyTextShort(day.total), style = Daylo.type.label, color = Daylo.colors.textMuted)
                }
                DayloCard {
                    day.expenses.forEachIndexed { index, expense ->
                        val category = expense.categoryId?.let { state.categories[it] }
                        val subtitle = listOfNotNull(
                            category.label().takeIf { expense.note.isNotBlank() },
                            stringResource(Res.string.expenses_from_bill).takeIf { expense.billId != null },
                        ).joinToString(" · ").ifEmpty { null }
                        DayloListRow(
                            title = expense.note.ifBlank { category.label() },
                            subtitle = subtitle,
                            showDivider = index > 0,
                            leading = {
                                DayloIconSquare(
                                    if (expense.billId != null) DayloIcons.Bill else DayloIcons.Money,
                                    category.color(),
                                    size = 40.dp,
                                    iconSize = 20.dp,
                                )
                            },
                            trailing = { DayloText(moneyTextShort(expense.amount), style = Daylo.type.heading, maxLines = 1) },
                            onClick = { onIntent(ExpensesIntent.Open(expense.id)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeToSpendTile(safe: SafeToSpendSummary, onEdit: () -> Unit) {
    val numbers = LocalDayloNumbers.current
    val accent = if (safe.onTrack) Daylo.colors.amber else Daylo.colors.rose
    val symbol = currencySymbol()
    val tilt = rememberDayloTiltState()
    DayloTile(
        color = accent,
        modifier = Modifier
            .dayloTilt(tilt, subtle = true)
            .dayloFoil(tilt, style = DayloFoilStyle.Prism, intensity = 0.28f),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DayloText(stringResource(Res.string.expenses_safe_today), style = Daylo.type.label, color = Daylo.colors.textMuted)
            DayloChip(
                text = stringResource(if (safe.onTrack) Res.string.expenses_pace_on_track else Res.string.expenses_pace_ahead),
                color = if (safe.onTrack) Daylo.colors.sage else Daylo.colors.rose,
            )
        }
        DayloRollingNumber(
            value = safe.safeToday.piasters / 100L,
            style = Daylo.type.display,
            color = accent,
            format = { "${numbers(it)} $symbol" },
        )
        DayloText(
            stringResource(
                Res.string.expenses_cycle_day,
                numbers(safe.dayOfCycle.toLong()),
                numbers(safe.totalDaysInCycle.toLong()),
                moneyText(safe.cycleSpent, showPiasters = false),
            ),
            style = Daylo.type.caption,
            color = Daylo.colors.textMuted,
        )
        DayloVelocityChart(
            dailyCumulative = safe.dailyCumulativePiasters,
            budgetCapPiasters = safe.monthlyBudget.piasters,
            totalDays = safe.totalDaysInCycle,
            color = accent,
            contentDescription = stringResource(Res.string.expenses_velocity_desc),
            modifier = Modifier.padding(top = 8.dp),
        )
        DayloPillButton(
            text = stringResource(Res.string.expenses_budget_edit),
            onClick = onEdit,
            color = Daylo.colors.surfaceAlt,
            compact = true,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun TotalTile(summary: MonthSummary, showBudgetCta: Boolean, onSetBudget: () -> Unit) {
    val monthName = DayloFormat.monthYear(summary.month, LocalAppLocale.current)
    DayloTile(color = DayloSection.Expenses.accent()) {
        DayloText(stringResource(Res.string.expenses_spent_in, monthName), style = Daylo.type.label, color = Daylo.colors.textMuted)
        DayloText(moneyText(summary.total, showPiasters = false), style = Daylo.type.display, maxLines = 1)
        if (showBudgetCta) {
            DayloPillButton(
                text = stringResource(Res.string.expenses_budget_set_cta),
                onClick = onSetBudget,
                color = Daylo.colors.surfaceAlt,
                compact = true,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun BudgetEditorCard(state: ExpensesState, onIntent: (ExpensesIntent) -> Unit) {
    val numbers = LocalDayloNumbers.current
    val initialText = state.budgetInput?.let { (it.piasters / 100L).toString() }.orEmpty()
    val amountState = remember(state.budgetFormVersion) { TextFieldState(initialText) }
    LaunchedEffect(amountState) {
        snapshotFlow { amountState.text.toString() }.collect { raw ->
            onIntent(ExpensesIntent.BudgetAmountInput(MoneyInput.parse(raw)))
        }
    }
    DayloCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DayloText(stringResource(Res.string.expenses_budget_monthly), style = Daylo.type.heading)
            DayloAmountField(state = amountState, currency = currencySymbol())
            DayloStepper(
                value = state.cycleDayInput,
                onValueChange = { onIntent(ExpensesIntent.CycleDayInput(it)) },
                valueText = numbers(state.cycleDayInput.toLong()),
                range = SafeToSpendCalculator.MIN_CYCLE_DAY..SafeToSpendCalculator.MAX_CYCLE_DAY,
                label = stringResource(Res.string.expenses_budget_cycle_day),
            )
            DayloPillButton(
                text = stringResource(Res.string.expenses_budget_save),
                onClick = { onIntent(ExpensesIntent.SaveBudget) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PendingCapturesCard(items: List<CapturedTransaction>, onIntent: (ExpensesIntent) -> Unit) {
    val shockwave = rememberDayloShockwaveState()
    val scope = rememberCoroutineScope()
    DayloCard(Modifier.dayloShockwave(shockwave)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayloText(stringResource(Res.string.expenses_auto_capture_inbox), style = Daylo.type.label, color = Daylo.colors.amber)
            items.forEachIndexed { index, tx ->
                val dissolve = remember(tx.id) { Animatable(0f) }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .dayloDisintegrate { dissolve.value }
                        .padding(top = if (index > 0) 6.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            DayloText(tx.merchant, style = Daylo.type.heading, maxLines = 1)
                            DayloText(tx.provider, style = Daylo.type.caption, color = Daylo.colors.textMuted)
                        }
                        DayloText(moneyTextShort(tx.amount), style = Daylo.type.heading, color = Daylo.colors.amber, maxLines = 1)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayloPillButton(
                            text = stringResource(Res.string.expenses_auto_capture_ignore),
                            onClick = {
                                scope.launch {
                                    dissolve.animateTo(1f, tween(450))
                                    onIntent(ExpensesIntent.DismissCapture(tx.id))
                                }
                            },
                            color = Daylo.colors.surfaceAlt,
                            compact = true,
                            modifier = Modifier.weight(1f),
                        )
                        DayloPillButton(
                            text = stringResource(Res.string.expenses_auto_capture_confirm),
                            onClick = {
                                shockwave.trigger()
                                onIntent(ExpensesIntent.ConfirmCapture(tx.id))
                            },
                            color = Daylo.colors.amber,
                            compact = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasteBankAlertCard(state: ExpensesState, onIntent: (ExpensesIntent) -> Unit, shakeTick: Int = 0) {
    val fieldState = remember(state.pasteFormVersion) { TextFieldState(state.pasteInput) }
    LaunchedEffect(fieldState) {
        snapshotFlow { fieldState.text.toString() }.collect { raw ->
            onIntent(ExpensesIntent.PasteInputChanged(raw))
        }
    }
    DayloCard(Modifier.dayloShake(shakeTick.takeIf { it > 0 })) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DayloText(stringResource(Res.string.expenses_paste_title), style = Daylo.type.heading)
            DayloText(
                stringResource(Res.string.expenses_paste_body),
                style = Daylo.type.caption,
                color = Daylo.colors.textMuted,
            )
            DayloTextField(
                state = fieldState,
                placeholder = stringResource(Res.string.expenses_paste_hint),
            )
            DayloPillButton(
                text = stringResource(Res.string.expenses_paste_action),
                onClick = { onIntent(ExpensesIntent.ParsePastedInput) },
                enabled = state.pasteInput.isNotBlank(),
                color = Daylo.colors.amber,
                compact = true,
            )
        }
    }
}

@Composable
private fun MonthSwitcher(state: ExpensesState, onIntent: (ExpensesIntent) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        DayloIconButton(
            icon = DayloIcons.ChevronBack,
            contentDescription = stringResource(Res.string.expenses_previous_month),
            onClick = { onIntent(ExpensesIntent.PreviousMonth) },
        )
        DayloText(
            DayloFormat.monthYear(state.month, LocalAppLocale.current),
            style = Daylo.type.heading,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (state.canGoForward) {
            DayloIconButton(
                icon = DayloIcons.Chevron,
                contentDescription = stringResource(Res.string.expenses_next_month),
                onClick = { onIntent(ExpensesIntent.NextMonth) },
            )
        } else {
            Box(Modifier.size(48.dp))
        }
    }
}

@Composable
private fun AddButton(onIntent: (ExpensesIntent) -> Unit) {
    DayloPillButton(
        text = stringResource(Res.string.expenses_add),
        onClick = { onIntent(ExpensesIntent.Add) },
        icon = DayloIcons.Plus,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CategoryCard(summary: MonthSummary, state: ExpensesState) {
    val numbers = LocalDayloNumbers.current
    val percent = stringResource(Res.string.expenses_percent_sign)
    val rows = summary.byCategory.map { share ->
        val category = share.categoryId?.let { state.categories[it] }
        Triple(category.label(), category.color(), share)
    }
    val description = rows.joinToString(", ") { (label, _, share) -> "$label ${numbers(MonthMath.percent(share.total, summary.total).toLong())}$percent" }
    DayloCard {
        DayloStackedBar(
            parts = rows.map { (_, color, share) -> DayloBarPart(share.total.piasters.toFloat(), color) },
            contentDescription = description,
        )
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { (label, color, share) ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                    DayloText(label, modifier = Modifier.weight(1f), maxLines = 1)
                    DayloText(
                        numbers(MonthMath.percent(share.total, summary.total).toLong()) + percent,
                        style = Daylo.type.label,
                        color = Daylo.colors.textMuted,
                    )
                    DayloText(moneyText(share.total, showPiasters = false), style = Daylo.type.heading, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DayChartCard(summary: MonthSummary, state: ExpensesState) {
    val highest = summary.byDay.maxByOrNull { it.piasters }
    val todayIndex = if (state.isCurrentMonth) state.today.day - 1 else null
    DayloCard {
        DayloBarChart(
            values = summary.byDay.map { it.piasters },
            color = DayloSection.Expenses.accent(),
            highlight = todayIndex,
            contentDescription = stringResource(Res.string.expenses_chart_description, highest?.let { moneyText(it, showPiasters = false) }.orEmpty()),
        )
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            val numbers = LocalDayloNumbers.current
            DayloText(numbers(1), style = Daylo.type.caption, color = Daylo.colors.textMuted, modifier = Modifier.weight(1f))
            DayloText(numbers(summary.byDay.size.toLong()), style = Daylo.type.caption, color = Daylo.colors.textMuted)
        }
    }
}
