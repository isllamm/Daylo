package app.daylo.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.reminders.NotificationAccess
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.water.api.WaterToday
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
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class TodayViewModel(
    private val clock: AppClock,
    private val medicine: MedicineToday,
    private val water: WaterToday,
    private val expenses: ExpensesToday,
    private val bills: BillsToday,
    private val reading: ReadingToday,
    private val notifications: NotificationAccess,
) : MviViewModel<TodayState, TodayIntent, TodayEffect>(TodayState()) {

    private val day = MutableStateFlow(clock.localNow().date)

    init {
        observeDay()
        reading.observeReadingNow()
            .onEach { book -> reduce { copy(readingNow = book) } }
            .launchIn(viewModelScope)
        onIntent(TodayIntent.Refresh)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeDay() {
        viewModelScope.launch {
            day.flatMapLatest { date ->
                combine(
                    medicine.observeDay(date),
                    water.observeDay(date),
                    expenses.observeMonthTotal(date.yearMonth),
                    bills.observeDue(until = date.plus(TodayState.BILLS_AHEAD_DAYS, DateTimeUnit.DAY)),
                ) { medicineDay, waterDay, spent, due ->
                    { state: TodayState -> state.copy(medicine = medicineDay, water = waterDay, monthSpend = spent, billsDue = due) }
                }
            }.collect { change -> reduce(change) }
        }
    }

    override suspend fun handle(intent: TodayIntent) {
        when (intent) {
            TodayIntent.Refresh -> {
                val now = clock.localNow()
                day.value = now.date
                reduce { copy(greeting = Greeting.forHour(now.hour), date = now.date) }
                val allowed = notifications.isAllowed()
                reduce { copy(notificationsOff = !allowed) }
            }
            TodayIntent.OpenSettings -> send(TodayEffect.OpenSettings)
            TodayIntent.OpenMedicine -> send(TodayEffect.OpenMedicine)
            TodayIntent.AddMedicine -> send(TodayEffect.AddMedicine)
            TodayIntent.OpenWater -> send(TodayEffect.OpenWater)
            is TodayIntent.TakeDose -> {
                val date = state.value.date ?: return
                medicine.markTaken(intent.medicineId, date, intent.time)
                val name = state.value.medicine?.doses?.firstOrNull { it.medicineId == intent.medicineId }?.name ?: return
                send(TodayEffect.DoseTaken(name))
            }
            is TodayIntent.AddWater -> {
                water.add(intent.amountMl)
                send(TodayEffect.WaterAdded(intent.amountMl))
            }
            TodayIntent.TurnOnNotifications -> {
                val allowed = notifications.request(openSettingsIfBlocked = true)
                reduce { copy(notificationsOff = !allowed) }
            }
            TodayIntent.OpenExpenses -> send(TodayEffect.OpenExpenses)
            TodayIntent.OpenBills -> send(TodayEffect.OpenBills)
            is TodayIntent.PayBill -> {
                if (intent.billId in state.value.payingBills) return
                reduce { copy(payingBills = payingBills + intent.billId) }
                try {
                    bills.markPaid(intent.billId)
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
                    reading.addPages(intent.bookId)
                } finally {
                    reduce { copy(readingBusy = false) }
                }
            }
        }
    }
}
