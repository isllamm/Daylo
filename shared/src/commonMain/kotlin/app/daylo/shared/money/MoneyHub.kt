package app.daylo.shared.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.feature.bills.impl.presentation.BillsRoute
import app.daylo.feature.expenses.impl.presentation.ExpensesRoute
import app.daylo.feature.savings.presentation.SavingsRoute
import app.daylo.shared.navigation.AppKey
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.navigation.MoneySegment
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.money_bills
import app.daylo.shared.resources.money_expenses
import app.daylo.shared.resources.money_savings
import app.daylo.shared.resources.tab_money
import org.jetbrains.compose.resources.stringResource

/** The Money tab: Expenses, Bills or Savings, picked at the top. */
@Composable
internal fun MoneyHub(navigator: AppNavigator) {
    val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DayloScreenHeader(stringResource(Res.string.tab_money))
            DayloSegments(
                options = MoneySegment.entries,
                selected = navigator.moneySegment,
                onSelect = { navigator.moneySegment = it },
                label = { segment ->
                    stringResource(
                        when (segment) {
                            MoneySegment.Expenses -> Res.string.money_expenses
                            MoneySegment.Bills -> Res.string.money_bills
                            MoneySegment.Savings -> Res.string.money_savings
                        },
                    )
                },
            )
        }
    }
    when (navigator.moneySegment) {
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
