package app.daylo.feature.expenses.presentation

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import app.daylo.core.designsystem.component.DayloBarChart
import app.daylo.core.designsystem.component.DayloBarPart
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloStackedBar
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.monthYear
import app.daylo.core.ui.moneyText
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.expenses.domain.rules.MonthMath
import app.daylo.feature.expenses.domain.model.MonthSummary
import app.daylo.feature.expenses.presentation.resources.Res
import app.daylo.feature.expenses.presentation.resources.expenses_add
import app.daylo.feature.expenses.presentation.resources.expenses_by_category
import app.daylo.feature.expenses.presentation.resources.expenses_by_day
import app.daylo.feature.expenses.presentation.resources.expenses_chart_description
import app.daylo.feature.expenses.presentation.resources.expenses_empty_body
import app.daylo.feature.expenses.presentation.resources.expenses_empty_title
import app.daylo.feature.expenses.presentation.resources.expenses_from_bill
import app.daylo.feature.expenses.presentation.resources.expenses_next_month
import app.daylo.feature.expenses.presentation.resources.expenses_percent_sign
import app.daylo.feature.expenses.presentation.resources.expenses_previous_month
import app.daylo.feature.expenses.presentation.resources.expenses_spent_in
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.stringResource

/** The Expenses part of the Money tab. [header] is drawn at the top of the list. */
@Composable
fun ExpensesRoute(
    header: @Composable () -> Unit,
    onAddExpense: () -> Unit,
    onOpenExpense: (Long) -> Unit,
    viewModel: ExpensesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(ExpensesIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ExpensesEffect.Add -> onAddExpense()
            is ExpensesEffect.Open -> onOpenExpense(effect.expenseId)
        }
    }
    ExpensesScreen(state, viewModel::onIntent, header)
}

@Composable
fun ExpensesScreen(
    state: ExpensesState,
    onIntent: (ExpensesIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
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
        if (state.loading || summary == null) return@LazyColumn

        item { TotalTile(summary) }
        if (summary.days.isEmpty()) {
            item {
                DayloCard {
                    DayloEmptyState(
                        icon = DayloIcons.Money,
                        color = DayloSection.Expenses.color,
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
                            leading = { DayloIconSquare(if (expense.billId != null) DayloIcons.Bill else DayloIcons.Money, category.color(), size = 40.dp, iconSize = 20.dp) },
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
            Box(Modifier.size(44.dp))
        }
    }
}

@Composable
private fun TotalTile(summary: MonthSummary) {
    val monthName = DayloFormat.monthYear(summary.month, LocalAppLocale.current)
    DayloTile(color = DayloSection.Expenses.color) {
        DayloText(stringResource(Res.string.expenses_spent_in, monthName), style = Daylo.type.label, color = DayloPalette.Ink)
        DayloText(moneyText(summary.total, showPiasters = false), style = Daylo.type.display, color = DayloPalette.Ink, maxLines = 1)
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
            color = DayloSection.Expenses.color,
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
