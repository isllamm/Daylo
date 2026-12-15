package app.daylo.feature.today.domain.usecase

import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.prayer.api.PrayerToday
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.today.domain.model.TodayDashboard
import app.daylo.feature.today.domain.repository.TodayNotificationGateway
import app.daylo.feature.water.api.WaterToday
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

class ObserveTodayDashboardUseCase(
    private val medicine: MedicineToday,
    private val water: WaterToday,
    private val expenses: ExpensesToday,
    private val bills: BillsToday,
    private val prayer: PrayerToday,
) {
    operator fun invoke(date: LocalDate, billsAheadDays: Int): Flow<TodayDashboard> = combine(
        medicine.observeDay(date),
        water.observeDay(date),
        expenses.observeMonthTotal(date.yearMonth),
        bills.observeDue(until = date.plus(billsAheadDays, DateTimeUnit.DAY)),
        prayer.observeDay(date),
    ) { medicineDay, waterDay, spent, due, prayerDay ->
        TodayDashboard(medicineDay, waterDay, spent, due, prayerDay)
    }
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

class CheckTodayNotificationsUseCase(private val gateway: TodayNotificationGateway) {
    suspend operator fun invoke(): Boolean = gateway.isAllowed()
}

class RequestTodayNotificationsUseCase(private val gateway: TodayNotificationGateway) {
    suspend operator fun invoke(openSettingsIfBlocked: Boolean): Boolean = gateway.request(openSettingsIfBlocked)
}
