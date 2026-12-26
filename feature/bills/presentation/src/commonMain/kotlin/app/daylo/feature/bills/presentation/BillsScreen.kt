package app.daylo.feature.bills.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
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
import app.daylo.core.common.Money
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloRollingNumber
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.dayloTilt
import app.daylo.core.designsystem.component.rememberDayloTiltState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.bills.domain.model.Bill
import app.daylo.feature.bills.presentation.resources.Res
import app.daylo.feature.bills.presentation.resources.bills_active_count
import app.daylo.feature.bills.presentation.resources.bills_add
import app.daylo.feature.bills.presentation.resources.bills_empty_body
import app.daylo.feature.bills.presentation.resources.bills_empty_title
import app.daylo.feature.bills.presentation.resources.bills_mark_paid
import app.daylo.feature.bills.presentation.resources.bills_mark_paid_label
import app.daylo.feature.bills.presentation.resources.bills_paid_toast
import app.daylo.feature.bills.presentation.resources.bills_paused
import app.daylo.feature.bills.presentation.resources.bills_per_month
import app.daylo.feature.bills.presentation.resources.bills_upcoming
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** The Bills part of the Money tab. [header] is drawn at the top of the list. */
@Composable
fun BillsRoute(
    header: @Composable () -> Unit,
    onAddBill: () -> Unit,
    onOpenBill: (Long) -> Unit,
    viewModel: BillsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(BillsIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            BillsEffect.Add -> onAddBill()
            is BillsEffect.Open -> onOpenBill(effect.billId)
            BillsEffect.Paid -> toast.show(getString(Res.string.bills_paid_toast))
        }
    }
    BillsScreen(state, viewModel::onIntent, header)
}

@Composable
fun BillsScreen(
    state: BillsState,
    onIntent: (BillsIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val numbers = LocalDayloNumbers.current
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
        if (state.active.isEmpty() && state.paused.isEmpty()) {
            item {
                DayloCard {
                    DayloEmptyState(
                        icon = DayloIcons.Bill,
                        color = DayloSection.Bills.color,
                        title = stringResource(Res.string.bills_empty_title),
                        body = stringResource(Res.string.bills_empty_body),
                        actionText = stringResource(Res.string.bills_add),
                        onAction = { onIntent(BillsIntent.Add) },
                    )
                }
            }
            return@LazyColumn
        }

        item {
            val tilt = rememberDayloTiltState()
            val language = LocalAppLocale.current
            DayloTile(
                color = DayloSection.Bills.accent(),
                modifier = Modifier.dayloTilt(tilt, subtle = true),
            ) {
                DayloText(stringResource(Res.string.bills_per_month), style = Daylo.type.label, color = Daylo.colors.textMuted)
                DayloRollingNumber(
                    value = state.perMonth.piasters,
                    style = Daylo.type.display,
                    color = Daylo.colors.text,
                    format = { piasters -> DayloFormat.money(Money(piasters), language, showPiasters = false) },
                )
                DayloText(
                    stringResource(Res.string.bills_active_count, numbers(state.active.size.toLong())),
                    style = Daylo.type.label,
                    color = Daylo.colors.textMuted,
                )
            }
        }
        if (state.active.isNotEmpty()) {
            item { DayloSectionLabel(stringResource(Res.string.bills_upcoming)) }
            item {
                DayloCard {
                    state.active.forEachIndexed { index, bill ->
                        BillRow(bill, state.today, paying = bill.id in state.paying, showDivider = index > 0, onIntent = onIntent)
                    }
                }
            }
        }
        item {
            DayloPillButton(
                text = stringResource(Res.string.bills_add),
                onClick = { onIntent(BillsIntent.Add) },
                icon = DayloIcons.Plus,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.paused.isNotEmpty()) {
            item { DayloSectionLabel(stringResource(Res.string.bills_paused)) }
            item {
                DayloCard {
                    state.paused.forEachIndexed { index, bill ->
                        DayloListRow(
                            title = bill.name,
                            subtitle = moneyTextShort(bill.amount) + " · " + bill.cycleText(),
                            showDivider = index > 0,
                            leading = { DayloIconSquare(DayloIcons.Bill, Daylo.colors.surfaceAlt, size = 40.dp, iconSize = 20.dp) },
                            onClick = { onIntent(BillsIntent.Open(bill.id)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BillRow(bill: Bill, today: LocalDate, paying: Boolean, showDivider: Boolean, onIntent: (BillsIntent) -> Unit) {
    val due = dueText(today, bill.nextDue)
    val label = stringResource(Res.string.bills_mark_paid_label, bill.name)
    DayloListRow(
        title = bill.name,
        subtitle = moneyTextShort(bill.amount) + " · " + bill.cycleText(),
        showDivider = showDivider,
        leading = { DayloIconSquare(DayloIcons.Bill, DayloSection.Bills.color, size = 40.dp, iconSize = 20.dp) },
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isSoon(today, bill.nextDue)) {
                    DayloChip(due, DayloPalette.Coral)
                } else {
                    DayloText(due, style = Daylo.type.caption, color = Daylo.colors.textMuted)
                }
                var popToggle by remember { mutableStateOf(false) }
                DayloPillButton(
                    text = stringResource(Res.string.bills_mark_paid),
                    onClick = {
                        popToggle = !popToggle
                        onIntent(BillsIntent.MarkPaid(bill.id))
                    },
                    enabled = !paying,
                    color = Daylo.colors.surfaceAlt,
                    compact = true,
                    modifier = Modifier
                        .dayloPop(popToggle, listOf(DayloSection.Bills.accent(), Daylo.colors.sage))
                        .semantics { contentDescription = label },
                )
            }
        },
        onClick = { onIntent(BillsIntent.Open(bill.id)) },
    )
}
