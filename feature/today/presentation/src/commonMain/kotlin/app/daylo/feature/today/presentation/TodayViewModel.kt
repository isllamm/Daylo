package app.daylo.feature.today.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.HijriDate
import app.daylo.core.common.localNow
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.today.domain.rules.Greeting
import app.daylo.feature.today.domain.usecase.AddWaterFromTodayUseCase
import app.daylo.feature.today.domain.usecase.CarryOverTasksToTomorrowUseCase
import app.daylo.feature.today.domain.usecase.CheckTodayNotificationsUseCase
import app.daylo.feature.today.domain.usecase.ConfirmCaptureFromTodayUseCase
import app.daylo.feature.today.domain.usecase.DismissCaptureFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ObserveHiddenModulesUseCase
import app.daylo.feature.today.domain.usecase.ObserveReadingNowUseCase
import app.daylo.feature.today.domain.usecase.ObserveTodayDashboardUseCase
import app.daylo.feature.today.domain.usecase.PayBillFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ReadPagesFromTodayUseCase
import app.daylo.feature.today.domain.usecase.RequestTodayNotificationsUseCase
import app.daylo.feature.today.domain.usecase.TakeDoseFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ToggleHomeModuleUseCase
import app.daylo.feature.today.domain.usecase.TogglePrayerFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ToggleTaskFromTodayUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class TodayStore(
    private val clock: AppClock,
    private val observeDashboard: ObserveTodayDashboardUseCase,
    private val observeReadingNow: ObserveReadingNowUseCase,
    private val observeHiddenModules: ObserveHiddenModulesUseCase,
    private val toggleHomeModule: ToggleHomeModuleUseCase,
    private val togglePrayer: TogglePrayerFromTodayUseCase,
    private val toggleTask: ToggleTaskFromTodayUseCase,
    private val carryOverTasks: CarryOverTasksToTomorrowUseCase,
    private val confirmCapture: ConfirmCaptureFromTodayUseCase,
    private val dismissCapture: DismissCaptureFromTodayUseCase,
    private val takeDose: TakeDoseFromTodayUseCase,
    private val addWater: AddWaterFromTodayUseCase,
    private val payBill: PayBillFromTodayUseCase,
    private val readPages: ReadPagesFromTodayUseCase,
    private val checkNotifications: CheckTodayNotificationsUseCase,
    private val requestNotifications: RequestTodayNotificationsUseCase,
) : BaseUdfStore<TodayState, TodayIntent, TodayEffect>(TodayState()) {

    private val day = MutableStateFlow(clock.localNow().date)

    override fun onStart(scope: CoroutineScope) {
        observeDay(scope)
        observeReadingNow()
            .onEach { book -> reduce { copy(readingNow = book) } }
            .launchIn(scope)
        observeHiddenModules()
            .onEach { hidden -> reduce { copy(hiddenModules = hidden) } }
            .launchIn(scope)
        onIntent(TodayIntent.Refresh)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeDay(scope: CoroutineScope) {
        scope.launch {
            day.flatMapLatest { date ->
                observeDashboard(date, TodayState.BILLS_AHEAD_DAYS)
            }.collect { dashboard ->
                reduce {
                    copy(
                        medicine = dashboard.medicine,
                        water = dashboard.water,
                        prayer = dashboard.prayer,
                        monthSpend = dashboard.monthSpend,
                        safeToSpend = dashboard.safeToSpend,
                        pendingCaptures = dashboard.pendingCaptures,
                        billsDue = dashboard.billsDue,
                        tasks = dashboard.tasks,
                        weeklyFocusMinutes = dashboard.weeklyFocusMinutes,
                    )
                }
            }
        }
    }

    override suspend fun handle(intent: TodayIntent) {
        when (intent) {
            TodayIntent.Refresh -> {
                val now = clock.localNow()
                day.value = now.date
                reduce {
                    copy(
                        greeting = Greeting.forHour(now.hour),
                        hour = now.hour,
                        date = now.date,
                        hijriDate = HijriDate.fromGregorian(now.date),
                    )
                }
                val allowed = checkNotifications()
                reduce { copy(notificationsOff = !allowed) }
            }
            TodayIntent.OpenAssistant -> send(TodayEffect.OpenAssistant)
            TodayIntent.OpenSettings -> send(TodayEffect.OpenSettings)
            TodayIntent.OpenPrayer -> send(TodayEffect.OpenPrayer)
            is TodayIntent.TogglePrayer -> {
                val date = state.value.date ?: return
                togglePrayer(date, intent.prayer, intent.prayed)
            }
            is TodayIntent.ToggleTask -> toggleTask(intent.taskId, intent.done)
            TodayIntent.CarryOverTasksToTomorrow -> {
                val date = state.value.date ?: return
                carryOverTasks(date)
                send(TodayEffect.TasksMovedToTomorrow)
            }
            TodayIntent.OpenMedicine -> send(TodayEffect.OpenMedicine)
            TodayIntent.AddMedicine -> send(TodayEffect.AddMedicine)
            TodayIntent.OpenWater -> send(TodayEffect.OpenWater)
            is TodayIntent.TakeDose -> {
                val date = state.value.date ?: return
                takeDose(intent.medicineId, date, intent.time)
                val name = state.value.medicine?.doses?.firstOrNull { it.medicineId == intent.medicineId }?.name ?: return
                send(TodayEffect.DoseTaken(name))
            }
            is TodayIntent.AddWater -> {
                addWater(intent.amountMl)
                send(TodayEffect.WaterAdded(intent.amountMl))
            }
            TodayIntent.TurnOnNotifications -> {
                val allowed = requestNotifications(openSettingsIfBlocked = true)
                reduce { copy(notificationsOff = !allowed) }
            }
            TodayIntent.OpenExpenses -> send(TodayEffect.OpenExpenses)
            TodayIntent.OpenBills -> send(TodayEffect.OpenBills)
            is TodayIntent.PayBill -> {
                if (intent.billId in state.value.payingBills) return
                reduce { copy(payingBills = payingBills + intent.billId) }
                try {
                    payBill(intent.billId)
                } finally {
                    reduce { copy(payingBills = payingBills - intent.billId) }
                }
                send(TodayEffect.BillPaid)
            }
            TodayIntent.OpenReading -> send(TodayEffect.OpenReading)
            is TodayIntent.ReadPages -> {
                if (state.value.readingBusy) return
                reduce { copy(readingBusy = true) }
                try {
                    readPages(intent.bookId)
                } finally {
                    reduce { copy(readingBusy = false) }
                }
            }
            is TodayIntent.ConfirmCapture -> {
                if (confirmCapture(intent.id)) {
                    send(TodayEffect.CaptureConfirmed)
                }
            }
            is TodayIntent.DismissCapture -> dismissCapture(intent.id)
            is TodayIntent.ToggleModuleVisibility -> toggleHomeModule(intent.module)
            TodayIntent.ToggleCompletedEarlier -> reduce { copy(showCompletedEarlier = !showCompletedEarlier) }
        }
    }
}

class TodayViewModel(store: TodayStore) :
    UdfViewModel<TodayState, TodayIntent, TodayEffect>(store)
