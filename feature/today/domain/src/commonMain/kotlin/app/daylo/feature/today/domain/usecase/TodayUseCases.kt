package app.daylo.feature.today.domain.usecase

import app.daylo.core.common.settings.HomeModule
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.api.PrayerToday
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.rituals.api.RitualsToday
import app.daylo.feature.today.domain.model.TodayDashboard
import app.daylo.feature.today.domain.repository.TodayNotificationGateway
import app.daylo.feature.water.api.WaterToday
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

class ObserveTodayDashboardUseCase(
    private val medicine: MedicineToday,
    private val water: WaterToday,
    private val expenses: ExpensesToday,
    private val bills: BillsToday,
    private val prayer: PrayerToday,
    private val rituals: RitualsToday,
) {
    operator fun invoke(date: LocalDate, billsAheadDays: Int): Flow<TodayDashboard> {
        val core = combine(
            medicine.observeDay(date),
            water.observeDay(date),
            expenses.observeMonthTotal(date.yearMonth),
            bills.observeDue(until = date.plus(billsAheadDays, DateTimeUnit.DAY)),
            prayer.observeDay(date),
        ) { medicineDay, waterDay, spent, due, prayerDay ->
            TodayDashboard(medicineDay, waterDay, spent, due, prayerDay)
        }
        val extra = combine(
            expenses.observeSafeToSpend(date),
            expenses.observePendingCaptures(),
            rituals.observeTasks(date),
            rituals.observeFocusMinutesBetween(date.minus(6, DateTimeUnit.DAY), date),
        ) { safe, pending, tasks, focusMinutes ->
            Quad(safe, pending, tasks, focusMinutes)
        }
        return combine(core, extra) { dashboard, (safe, pending, tasks, focusMinutes) ->
            dashboard.copy(
                safeToSpend = safe,
                pendingCaptures = pending,
                tasks = tasks,
                weeklyFocusMinutes = focusMinutes,
            )
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}

class ObserveReadingNowUseCase(private val reading: ReadingToday) {
    operator fun invoke(): Flow<BookNow?> = reading.observeReadingNow()
}

class TakeDoseFromTodayUseCase(private val medicine: MedicineToday) {
    suspend operator fun invoke(medicineId: Long, date: LocalDate, time: LocalTime) =
        medicine.markTaken(medicineId, date, time)
}

class AddWaterFromTodayUseCase(private val water: WaterToday) {
    suspend operator fun invoke(amountMl: Int): Long = water.add(amountMl)
}

class PayBillFromTodayUseCase(private val bills: BillsToday) {
    suspend operator fun invoke(billId: Long) = bills.markPaid(billId)
}

class ReadPagesFromTodayUseCase(private val reading: ReadingToday) {
    suspend operator fun invoke(bookId: Long) = reading.addPages(bookId)
}

class TogglePrayerFromTodayUseCase(private val prayer: PrayerToday) {
    suspend operator fun invoke(date: LocalDate, name: PrayerName, prayed: Boolean) =
        prayer.setPrayed(date, name, prayed)
}

class ConfirmCaptureFromTodayUseCase(private val expenses: ExpensesToday) {
    suspend operator fun invoke(id: Long): Boolean = expenses.confirmCapture(id)
}

class DismissCaptureFromTodayUseCase(private val expenses: ExpensesToday) {
    suspend operator fun invoke(id: Long) = expenses.dismissCapture(id)
}

class ObserveHiddenModulesUseCase(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<Set<HomeModule>> =
        settings.settings.map { it.hiddenModules }.distinctUntilChanged()
}

class ToggleHomeModuleUseCase(private val settings: SettingsRepository) {
    suspend operator fun invoke(module: HomeModule) {
        val currentlyHidden = module in settings.settings.first().hiddenModules
        settings.setModuleHidden(module, !currentlyHidden)
    }
}

class CheckTodayNotificationsUseCase(private val gateway: TodayNotificationGateway) {
    suspend operator fun invoke(): Boolean = gateway.isAllowed()
}

class RequestTodayNotificationsUseCase(private val gateway: TodayNotificationGateway) {
    suspend operator fun invoke(openSettingsIfBlocked: Boolean): Boolean = gateway.request(openSettingsIfBlocked)
}

class ToggleTaskFromTodayUseCase(private val rituals: RitualsToday) {
    suspend operator fun invoke(taskId: Long, done: Boolean) = rituals.toggleTask(taskId, done)
}

class CarryOverTasksToTomorrowUseCase(private val rituals: RitualsToday) {
    suspend operator fun invoke(today: LocalDate) {
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        rituals.carryOverUnfinished(beforeDate = tomorrow, targetDate = tomorrow)
    }
}
