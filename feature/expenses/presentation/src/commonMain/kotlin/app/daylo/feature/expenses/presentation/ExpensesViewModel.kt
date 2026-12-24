package app.daylo.feature.expenses.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.expenses.domain.rules.MonthMath
import app.daylo.feature.expenses.domain.rules.SafeToSpendCalculator
import app.daylo.feature.expenses.domain.usecase.CheckCaptureAccessUseCase
import app.daylo.feature.expenses.domain.usecase.ConfirmCapturedTransactionUseCase
import app.daylo.feature.expenses.domain.usecase.DismissCapturedTransactionUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveBudgetSettingsUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveCategoriesUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveMonthExpensesUseCase
import app.daylo.feature.expenses.domain.usecase.ObservePendingCapturesUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveSafeToSpendUseCase
import app.daylo.feature.expenses.domain.usecase.OpenCaptureSettingsUseCase
import app.daylo.feature.expenses.domain.usecase.SaveBudgetSettingsUseCase
import app.daylo.feature.expenses.domain.usecase.SetAutoCaptureEnabledUseCase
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
    private val observeBudgetSettings: ObserveBudgetSettingsUseCase,
    private val saveBudgetSettings: SaveBudgetSettingsUseCase,
    private val setAutoCaptureEnabled: SetAutoCaptureEnabledUseCase,
    private val observeSafeToSpend: ObserveSafeToSpendUseCase,
    private val observePendingCaptures: ObservePendingCapturesUseCase,
    private val confirmCaptured: ConfirmCapturedTransactionUseCase,
    private val dismissCaptured: DismissCapturedTransactionUseCase,
    private val checkCaptureAccess: CheckCaptureAccessUseCase,
    private val openCaptureSettings: OpenCaptureSettingsUseCase,
    private val clock: AppClock,
) : BaseUdfStore<ExpensesState, ExpensesIntent, ExpensesEffect>(
    clock.today().let {
        ExpensesState(
            today = it,
            month = it.yearMonth,
            captureSupported = checkCaptureAccess.isSupported,
            capturePermissionGranted = checkCaptureAccess(),
        )
    },
) {
    private val month = MutableStateFlow(state.value.month)
    private val todayFlow = MutableStateFlow(state.value.today)

    override fun onStart(scope: CoroutineScope) {
        month.flatMapLatest { shown ->
            combine(observeMonthExpenses(shown), observeCategories()) { expenses, categories ->
                MonthMath.summarize(shown, expenses) to categories
            }
        }.onEach { (summary, categories) ->
            reduce { copy(loading = false, summary = summary, categories = categories.associateBy { it.id }) }
        }.launchIn(scope)

        observeBudgetSettings()
            .onEach { settings ->
                reduce { copy(budgetSettings = settings) }
            }
            .launchIn(scope)

        todayFlow.flatMapLatest { today ->
            observeSafeToSpend(today)
        }.onEach { safe ->
            reduce { copy(safeToSpend = safe) }
        }.launchIn(scope)

        observePendingCaptures()
            .onEach { list ->
                reduce { copy(pendingCaptures = list) }
            }
            .launchIn(scope)
    }

    override suspend fun handle(intent: ExpensesIntent) {
        when (intent) {
            ExpensesIntent.PreviousMonth -> show(state.value.month.minusMonth())
            ExpensesIntent.NextMonth -> if (state.value.canGoForward) show(state.value.month.plusMonth())
            ExpensesIntent.Add -> send(ExpensesEffect.Add)
            is ExpensesIntent.Open -> send(ExpensesEffect.Open(intent.expenseId))
            ExpensesIntent.ToggleBudgetEditor -> {
                reduce {
                    val opening = !budgetEditorOpen
                    copy(
                        budgetEditorOpen = opening,
                        budgetInput = if (opening) budgetSettings.monthlyBudget else budgetInput,
                        cycleDayInput = if (opening) budgetSettings.cycleStartDay else cycleDayInput,
                        budgetFormVersion = if (opening) budgetFormVersion + 1 else budgetFormVersion,
                    )
                }
            }
            is ExpensesIntent.BudgetAmountInput -> reduce { copy(budgetInput = intent.amount) }
            is ExpensesIntent.CycleDayInput -> reduce {
                copy(cycleDayInput = intent.day.coerceIn(SafeToSpendCalculator.MIN_CYCLE_DAY, SafeToSpendCalculator.MAX_CYCLE_DAY))
            }
            ExpensesIntent.SaveBudget -> {
                saveBudgetSettings(state.value.budgetInput, state.value.cycleDayInput)
                reduce { copy(budgetEditorOpen = false) }
                send(ExpensesEffect.BudgetSaved)
            }
            is ExpensesIntent.ToggleAutoCapture -> {
                setAutoCaptureEnabled(intent.enabled)
                if (intent.enabled && !checkCaptureAccess()) {
                    openCaptureSettings()
                }
            }
            ExpensesIntent.OpenCaptureAccessSettings -> openCaptureSettings()
            is ExpensesIntent.ConfirmCapture -> {
                if (confirmCaptured(intent.id)) {
                    send(ExpensesEffect.CaptureConfirmed)
                }
            }
            is ExpensesIntent.DismissCapture -> dismissCaptured(intent.id)
            ExpensesIntent.Refresh -> {
                val today = clock.today()
                val previous = state.value.today
                val permission = checkCaptureAccess()
                reduce {
                    copy(
                        today = today,
                        captureSupported = checkCaptureAccess.isSupported,
                        capturePermissionGranted = permission,
                    )
                }
                if (today != previous) {
                    todayFlow.value = today
                    if (state.value.month == previous.yearMonth) show(today.yearMonth)
                }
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
