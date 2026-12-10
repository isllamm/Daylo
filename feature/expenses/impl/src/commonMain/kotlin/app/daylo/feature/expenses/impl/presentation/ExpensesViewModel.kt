package app.daylo.feature.expenses.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.expenses.impl.domain.Category
import app.daylo.feature.expenses.impl.domain.ExpenseRepository
import app.daylo.feature.expenses.impl.domain.MonthMath
import app.daylo.feature.expenses.impl.domain.MonthSummary
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth

data class ExpensesState(
    val loading: Boolean = true,
    val today: LocalDate,
    val month: YearMonth,
    val summary: MonthSummary? = null,
    val categories: Map<Long, Category> = emptyMap(),
) {
    /** You can't look at months that haven't started yet. */
    val canGoForward: Boolean get() = month < today.yearMonth
    val isCurrentMonth: Boolean get() = month == today.yearMonth
}

sealed interface ExpensesIntent {
    data object PreviousMonth : ExpensesIntent
    data object NextMonth : ExpensesIntent
    data object Add : ExpensesIntent
    data class Open(val expenseId: Long) : ExpensesIntent

    /** The screen came back: the day may have changed. */
    data object Refresh : ExpensesIntent
}

sealed interface ExpensesEffect {
    data object Add : ExpensesEffect
    data class Open(val expenseId: Long) : ExpensesEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class ExpensesViewModel(
    private val repository: ExpenseRepository,
    private val clock: AppClock,
) : MviViewModel<ExpensesState, ExpensesIntent, ExpensesEffect>(
    clock.today().let { ExpensesState(today = it, month = it.yearMonth) },
) {
    private val month = MutableStateFlow(state.value.month)

    init {
        month.flatMapLatest { shown ->
            combine(repository.observeMonth(shown), repository.observeCategories()) { expenses, categories ->
                MonthMath.summarize(shown, expenses) to categories
            }
        }.onEach { (summary, categories) ->
            reduce { copy(loading = false, summary = summary, categories = categories.associateBy { it.id }) }
        }.launchIn(viewModelScope)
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
