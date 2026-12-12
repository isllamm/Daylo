package app.daylo.shared.widget

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.lock.AppLock
import app.daylo.core.ui.AppText
import app.daylo.core.ui.DayloFormat
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.widget_am
import app.daylo.shared.resources.widget_bills_due
import app.daylo.shared.resources.widget_doses_done
import app.daylo.shared.resources.widget_locked
import app.daylo.shared.resources.widget_next_dose
import app.daylo.shared.resources.widget_no_bills
import app.daylo.shared.resources.widget_no_medicine
import app.daylo.shared.resources.widget_pm
import app.daylo.shared.resources.widget_title
import app.daylo.shared.resources.widget_water
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

data class NextDose(val name: String, val time: LocalTime)

/** What the home-screen widget shows. Plain values, so the widget only draws. */
data class TodaySummary(
    val date: LocalDate,
    /** App lock is on: the widget shows nothing private, because anyone can see the home screen. */
    val locked: Boolean,
    val hasMedicines: Boolean,
    /** The earliest dose today that is still open (it may be late); null when all are done. */
    val nextDose: NextDose?,
    val waterMl: Int,
    val goalMl: Int,
    /** Unpaid bills due within [BILLS_AHEAD_DAYS] days, overdue ones included. */
    val billsDue: Int,
) {
    companion object {
        /** The same window as the Today screen. */
        const val BILLS_AHEAD_DAYS = 7

        fun of(date: LocalDate, locked: Boolean, medicine: MedicineDay, water: WaterDay, bills: List<BillDue>): TodaySummary {
            val next = medicine.doses.filter { it.status == DoseStatus.Open }.minByOrNull { it.time }
            return TodaySummary(
                date = date,
                locked = locked,
                hasMedicines = medicine.hasMedicines,
                nextDose = next?.let { NextDose(it.name, it.time) },
                waterMl = water.totalMl,
                goalMl = water.goalMl,
                billsDue = bills.count { it.dueDate <= date.plus(BILLS_AHEAD_DAYS, DateTimeUnit.DAY) },
            )
        }
    }
}

/** Today's summary for the widget, kept current as the data and the date change. */
@Inject
@SingleIn(AppScope::class)
class TodaySummarySource(
    private val medicine: MedicineToday,
    private val water: WaterToday,
    private val bills: BillsToday,
    private val lock: AppLock,
    private val clock: AppClock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<TodaySummary> = days().flatMapLatest { date ->
        combine(
            lock.isOn,
            medicine.observeDay(date),
            water.observeDay(date),
            bills.observeDue(until = date.plus(TodaySummary.BILLS_AHEAD_DAYS, DateTimeUnit.DAY)),
        ) { locked, medicineDay, waterDay, due -> TodaySummary.of(date, locked, medicineDay, waterDay, due) }
    }.distinctUntilChanged()

    suspend fun current(): TodaySummary = observe().first()

    /** The date, checked every minute, so the summary moves to the next day at midnight. */
    private fun days(): Flow<LocalDate> = flow {
        while (true) {
            emit(clock.today())
            delay(1.minutes)
        }
    }.distinctUntilChanged()
}

/** The widget's lines, already in the app's language. */
data class TodayWidgetTexts(
    val title: String,
    val date: String,
    val locked: Boolean,
    val medicine: String,
    val water: String,
    /** 0 to 1, for the water bar. */
    val waterProgress: Float,
    val bills: String,
) {
    companion object {
        suspend fun of(summary: TodaySummary, text: AppText): TodayWidgetTexts {
            val language = text.languageTag()
            val title = text.get(Res.string.widget_title)
            val date = DayloFormat.skeletonDate(summary.date, "EEEdMMM", language)
            if (summary.locked) {
                return TodayWidgetTexts(title, date, locked = true, medicine = text.get(Res.string.widget_locked), water = "", waterProgress = 0f, bills = "")
            }
            val next = summary.nextDose
            val medicine = when {
                !summary.hasMedicines -> text.get(Res.string.widget_no_medicine)
                next == null -> text.get(Res.string.widget_doses_done)
                else -> text.get(Res.string.widget_next_dose, next.name) + " · " + timeText(next.time, text)
            }
            val water = text.get(Res.string.widget_water, text.number(summary.waterMl.toLong()), text.number(summary.goalMl.toLong()))
            val bills = if (summary.billsDue == 0) {
                text.get(Res.string.widget_no_bills)
            } else {
                text.plural(Res.plurals.widget_bills_due, summary.billsDue, text.number(summary.billsDue.toLong()))
            }
            val progress = if (summary.goalMl <= 0) 0f else (summary.waterMl.toFloat() / summary.goalMl).coerceIn(0f, 1f)
            return TodayWidgetTexts(title, date, locked = false, medicine = medicine, water = water, waterProgress = progress, bills = bills)
        }

        /** "9:05 PM" or "٩:٠٥ م". */
        private suspend fun timeText(time: LocalTime, text: AppText): String {
            val hour12 = (time.hour % 12).let { if (it == 0) 12 else it }
            val minute = text.number(time.minute.toLong()).let { if (time.minute < 10) text.number(0) + it else it }
            val period = text.get(if (time.hour < 12) Res.string.widget_am else Res.string.widget_pm)
            return text.number(hour12.toLong()) + ":" + minute + " " + period
        }
    }
}
