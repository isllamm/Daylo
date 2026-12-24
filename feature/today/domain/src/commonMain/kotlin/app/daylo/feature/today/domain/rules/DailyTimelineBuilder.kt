package app.daylo.feature.today.domain.rules

import app.daylo.core.common.Money
import app.daylo.core.common.settings.HomeModule
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.rituals.api.DailyTaskSummary
import app.daylo.feature.water.api.WaterDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Balanced daily progress across enabled pillars (never punitive red streaks). */
data class EquilibriumScore(
    val percent: Int,
    val completed: Int,
    val total: Int,
)

/** One chronological item inside the Prayer-Anchored Living Timeline. */
sealed interface TimelineEntry {
    val sortMinute: Int
    val completed: Boolean

    data class PrayerSlot(
        val prayer: PrayerName,
        val time: LocalTime,
        val prayed: Boolean,
        val isNext: Boolean,
    ) : TimelineEntry {
        override val sortMinute: Int = time.hour * 60 + time.minute
        override val completed: Boolean = prayed
    }

    data class DoseSlot(
        val medicineId: Long,
        val name: String,
        val dose: String,
        val time: LocalTime,
        val status: DoseStatus,
    ) : TimelineEntry {
        override val sortMinute: Int = time.hour * 60 + time.minute
        override val completed: Boolean = status != DoseStatus.Open
    }

    data class BillSlot(
        val billId: Long,
        val name: String,
        val amount: Money,
        val dueDate: LocalDate,
    ) : TimelineEntry {
        // Surface bills due today/overdue cleanly in the afternoon window.
        override val sortMinute: Int = 18 * 60
        override val completed: Boolean = false
    }

    data class ReadingSlot(
        val bookId: Long,
        val title: String,
        val currentPage: Int,
        val totalPages: Int?,
    ) : TimelineEntry {
        override val sortMinute: Int = 21 * 60 + 30
        override val completed: Boolean = totalPages != null && currentPage >= totalPages
    }

    data class TaskSlot(
        val taskId: Long,
        val title: String,
        val anchorPrayer: String?,
        val done: Boolean,
        override val sortMinute: Int,
    ) : TimelineEntry {
        override val completed: Boolean = done
    }
}

object DailyTimelineBuilder {
    fun build(
        prayer: PrayerDaySummary,
        medicine: MedicineDay?,
        billsDue: List<BillDue>,
        readingNow: BookNow?,
        hiddenModules: Set<HomeModule>,
        tasks: List<DailyTaskSummary> = emptyList(),
    ): List<TimelineEntry> = buildList {
        val nextPrayer = prayer.next?.takeIf { it.date == prayer.date }?.prayer
        prayer.slots.filter { it.prayer.isObligatory }.forEach { slot ->
            add(
                TimelineEntry.PrayerSlot(
                    prayer = slot.prayer,
                    time = slot.time,
                    prayed = slot.prayed,
                    isNext = slot.prayer == nextPrayer,
                ),
            )
        }
        if (HomeModule.Medicine !in hiddenModules && medicine != null) {
            medicine.doses.forEach { dose ->
                add(
                    TimelineEntry.DoseSlot(
                        medicineId = dose.medicineId,
                        name = dose.name,
                        dose = dose.dose,
                        time = dose.time,
                        status = dose.status,
                    ),
                )
            }
        }
        if (HomeModule.Bills !in hiddenModules) {
            billsDue.take(3).forEach { bill ->
                add(
                    TimelineEntry.BillSlot(
                        billId = bill.billId,
                        name = bill.name,
                        amount = bill.amount,
                        dueDate = bill.dueDate,
                    ),
                )
            }
        }
        if (HomeModule.Reading !in hiddenModules && readingNow != null) {
            add(
                TimelineEntry.ReadingSlot(
                    bookId = readingNow.bookId,
                    title = readingNow.title,
                    currentPage = readingNow.currentPage,
                    totalPages = readingNow.totalPages,
                ),
            )
        }
        val prayerMinutes = prayer.slots.associate { it.prayer.name.lowercase() to (it.time.hour * 60 + it.time.minute) }
        tasks.take(3).forEachIndexed { idx, task ->
            val anchoredMinute = task.anchorPrayer
                ?.lowercase()
                ?.let { prayerMinutes[it] }
                ?.plus(15)
                ?: (12 * 60 + 30 + idx)
            add(
                TimelineEntry.TaskSlot(
                    taskId = task.id,
                    title = task.title,
                    anchorPrayer = task.anchorPrayer,
                    done = task.done,
                    sortMinute = anchoredMinute,
                ),
            )
        }
    }.sortedBy { it.sortMinute }

    fun equilibrium(
        prayer: PrayerDaySummary,
        medicine: MedicineDay?,
        water: WaterDay?,
        hiddenModules: Set<HomeModule>,
    ): EquilibriumScore {
        var total = prayer.obligatoryCount.coerceAtLeast(1)
        var done = prayer.prayedCount.coerceAtMost(total)

        if (HomeModule.Medicine !in hiddenModules && medicine != null && medicine.doses.isNotEmpty()) {
            total += medicine.doses.size
            done += medicine.doses.count { it.status == DoseStatus.Taken }
        }
        if (HomeModule.Water !in hiddenModules && water != null && water.goalMl > 0) {
            total += 1
            if (water.totalMl >= water.goalMl) {
                done += 1
            } else if (water.totalMl >= (water.goalMl * 3) / 4) {
                // Gentle partial recognition when close to daily goal.
                done += 1
            }
        }
        val percent = ((done.toLong() * 100L) / total.coerceAtLeast(1).toLong()).toInt().coerceIn(0, 100)
        return EquilibriumScore(percent = percent, completed = done, total = total)
    }
}
