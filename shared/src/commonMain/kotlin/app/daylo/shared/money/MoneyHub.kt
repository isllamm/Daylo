package app.daylo.shared.money

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloRailItem
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloSectionRail
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.feature.bills.presentation.BillsRoute
import app.daylo.feature.expenses.presentation.ExpensesRoute
import app.daylo.feature.savings.presentation.SavingsRoute
import app.daylo.shared.navigation.AppKey
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.navigation.AssistantOrigin
import app.daylo.shared.navigation.MoneySegment
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.assistant_open
import app.daylo.shared.resources.money_bills
import app.daylo.shared.resources.money_expenses
import app.daylo.shared.resources.money_overline
import app.daylo.shared.resources.money_savings
import org.jetbrains.compose.resources.stringResource

/** The Money tab: Expenses, Bills or Savings, switched through a single-row Glint rail. */
@Composable
internal fun MoneyHub(navigator: AppNavigator) {
    val active = navigator.moneySegment
    val dir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val items = listOf(
        DayloRailItem(MoneySegment.Expenses, stringResource(Res.string.money_expenses), DayloIcons.Money, DayloSection.Expenses.accent()),
        DayloRailItem(MoneySegment.Bills, stringResource(Res.string.money_bills), DayloIcons.Bill, DayloSection.Bills.accent()),
        DayloRailItem(MoneySegment.Savings, stringResource(Res.string.money_savings), DayloIcons.Piggy, DayloSection.Savings.accent()),
    )

    val header: @Composable () -> Unit = {
        val title = items.first { it.value == active }.label
        val origin = when (active) {
            MoneySegment.Expenses -> AssistantOrigin.Expenses
            MoneySegment.Bills -> AssistantOrigin.Bills
            MoneySegment.Savings -> AssistantOrigin.Savings
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayloScreenHeader(
                title = title,
                overline = stringResource(Res.string.money_overline),
                trailing = {
                    DayloIconButton(
                        icon = DayloIcons.Sparkle,
                        contentDescription = stringResource(Res.string.assistant_open),
                        onClick = { navigator.navigate(AppKey.Assistant(origin)) },
                    )
                },
            )
            DayloSectionRail(
                items = items,
                selected = active,
                onSelect = { navigator.moneySegment = it },
            )
        }
    }

    AnimatedContent(
        targetState = active,
        transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            val sign = if (forward) dir else -dir
            (slideInHorizontally(tween(220)) { sign * it / 10 } + fadeIn(tween(200))) togetherWith
                (slideOutHorizontally(tween(180)) { -sign * it / 12 } + fadeOut(tween(150)))
        },
        label = "money-segment",
    ) { segment ->
        when (segment) {
            MoneySegment.Expenses -> ExpensesRoute(
                header = header,
                onAddExpense = { navigator.navigate(AppKey.ExpenseEdit(null)) },
                onOpenExpense = { navigator.navigate(AppKey.ExpenseEdit(it)) },
            )
            MoneySegment.Bills -> BillsRoute(
                header = header,
                onAddBill = { navigator.navigate(AppKey.BillEdit(null)) },
                onOpenBill = { navigator.navigate(AppKey.BillEdit(it)) },
            )
            MoneySegment.Savings -> SavingsRoute(
                header = header,
                onAddGoal = { navigator.navigate(AppKey.SavingsGoalEdit(null)) },
                onOpenGoal = { navigator.navigate(AppKey.SavingsGoal(it)) },
            )
        }
    }
}
