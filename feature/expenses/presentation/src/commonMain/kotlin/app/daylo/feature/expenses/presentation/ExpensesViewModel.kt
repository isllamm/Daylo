package app.daylo.feature.expenses.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.expenses.domain.rules.MonthMath
import app.daylo.feature.expenses.domain.usecase.ObserveCategoriesUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveMonthExpensesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class ExpensesStore(
    private val observeMonthExpenses: ObserveMonthExpensesUseCase,
    private val observeCategories: ObserveCategoriesUseCase,
    private val clock: AppClock,
) : BaseUdfStore<ExpensesState, ExpensesIntent, ExpensesEffect>(
    clock.today().let { ExpensesState(today = it, month = it.yearMonth) },
) {
    private val month = MutableStateFlow(state.value.month)

    override fun onStart(scope: CoroutineScope) {
        month.flatMapLatest { shown ->
            combine(observeMonthExpenses(shown), observeCategories()) { expenses, categories ->
                MonthMath.summarize(shown, expenses) to categories
            }
        }.onEach { (summary, categories) ->
            reduce { copy(loading = false, summary = summary, categories = categories.associateBy { it.id }) }
        }.launchIn(scope)
    }

    override suspend fun handle(intent: ExpensesIntent) {
        when (intent) {
            ExpensesIntent.PreviousMonth -> show(state.value.month.minusMonth())
            ExpensesIntent.NextMonth -> if (state.value.canGoForward) show(state.value.month.plusMonth())
            ExpensesIntent.Add -> send(ExpensesEffect.Add)
            is ExpensesIntent.Open -> send(ExpensesEffect.Open(intent.expenseId))
            ExpensesIntent.Refresh -> {
                val today = clock.today()
                val previous = state.value.today
                if (today == previous) return
                reduce { copy(today = today) }
                // Still showing "this month" from before midnight on the 1st: move on with the calendar.
                if (state.value.month == previous.yearMonth) show(today.yearMonth)
            }
        }
    }

    private fun show(shown: YearMonth) {
        reduce { copy(month = shown) }
        month.value = shown
    }
}

class ExpensesViewModel(store: ExpensesStore) :
    UdfViewModel<ExpensesState, ExpensesIntent, ExpensesEffect>(store)
