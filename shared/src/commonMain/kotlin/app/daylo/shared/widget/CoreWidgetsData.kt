package app.daylo.shared.widget

import app.daylo.core.common.AppClock
import app.daylo.core.common.HijriDate
import app.daylo.core.common.Money
import app.daylo.core.common.today
import app.daylo.core.lock.AppLock
import app.daylo.core.ui.AppText
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.dayMonth
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.expenses.api.SafeToSpendGlance
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.prayer.api.NextPrayerInfo
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.api.PrayerToday
import app.daylo.feature.rituals.api.DailyTaskSummary
import app.daylo.feature.rituals.api.RitualsToday
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.widget_add_short
import app.daylo.shared.resources.widget_currency_egp
import app.daylo.shared.resources.widget_locked
import app.daylo.shared.resources.widget_medicine_all_done
import app.daylo.shared.resources.widget_medicine_empty
import app.daylo.shared.resources.widget_medicine_title
import app.daylo.shared.resources.widget_money_bill_due
import app.daylo.shared.resources.widget_money_cycle_spent
import app.daylo.shared.resources.widget_money_month_label
import app.daylo.shared.resources.widget_money_note_coffee
import app.daylo.shared.resources.widget_money_note_food
import app.daylo.shared.resources.widget_money_note_fuel
import app.daylo.shared.resources.widget_money_preset_coffee
import app.daylo.shared.resources.widget_money_preset_food
import app.daylo.shared.resources.widget_money_preset_fuel
import app.daylo.shared.resources.widget_money_safe_label
import app.daylo.shared.resources.widget_money_title
import app.daylo.shared.resources.widget_paid_short
import app.daylo.shared.resources.widget_percent
import app.daylo.shared.resources.widget_prayer_all_done
import app.daylo.shared.resources.widget_prayer_next_label
import app.daylo.shared.resources.widget_prayer_title
import app.daylo.shared.resources.widget_ratio
import app.daylo.shared.resources.widget_refill_alert
import app.daylo.shared.resources.widget_take_short
import app.daylo.shared.resources.widget_tasks_all_done
import app.daylo.shared.resources.widget_tasks_empty
import app.daylo.shared.resources.widget_tasks_focus_min
import app.daylo.shared.resources.widget_tasks_title
import app.daylo.shared.resources.widget_water_add_250
import app.daylo.shared.resources.widget_water_add_500
import app.daylo.shared.resources.widget_water_goal_reached
import app.daylo.shared.resources.widget_water_left
import app.daylo.shared.resources.widget_water_of
import app.daylo.shared.resources.widget_water_title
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
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus

private suspend fun hijriText(date: LocalDate, text: AppText): String {
    val language = text.languageTag()
    val hijri = HijriDate.fromGregorian(date)
    return if (language.lowercase().startsWith("ar")) {
        val arDay = text.number(hijri.day.toLong())
        val arYear = text.number(hijri.year.toLong())
        hijri.formatAr { v -> if (v == hijri.day.toLong()) arDay else arYear }
    } else {
        hijri.formatEn()
    }
}

private suspend fun formatWholeMoney(money: Money, currency: String, text: AppText): String =
    "${text.number(money.piasters / 100L)} $currency"

private fun daysTicker(clock: AppClock): Flow<LocalDate> = flow {
    while (true) {
        emit(clock.today())
        delay(1.minutes)
    }
}.distinctUntilChanged()

// --- 1. Prayer Widget ---

data class PrayerWidgetSlot(
    val prayer: PrayerName,
    val time: LocalTime,
    val prayed: Boolean,
    val isNext: Boolean,
)

data class PrayerWidgetState(
    val date: LocalDate,
    val locked: Boolean,
    val cityNameEn: String,
    val cityNameAr: String,
    val next: NextPrayerInfo?,
    val slots: List<PrayerWidgetSlot>,
    val prayedCount: Int,
    val obligatoryCount: Int,
) {
    companion object {
        fun of(date: LocalDate, locked: Boolean, summary: PrayerDaySummary): PrayerWidgetState {
            val obligatory = summary.slots.filter { it.prayer.isObligatory }
            val nextPrayer = summary.next?.prayer
            val slots = obligatory.map { slot ->
                PrayerWidgetSlot(
                    prayer = slot.prayer,
                    time = slot.time,
                    prayed = slot.prayed,
                    isNext = slot.prayer == nextPrayer,
                )
            }
            return PrayerWidgetState(
                date = date,
                locked = locked,
                cityNameEn = summary.cityNameEn,
                cityNameAr = summary.cityNameAr,
                next = summary.next,
                slots = slots,
                prayedCount = slots.count { it.prayed },
                obligatoryCount = slots.size.coerceAtLeast(1),
            )
        }
    }
}

data class PrayerWidgetSlotTexts(
    val prayer: PrayerName,
    val name: String,
    val time: String,
    val prayed: Boolean,
    val isNext: Boolean,
)

data class PrayerWidgetTexts(
    val title: String,
    val locked: Boolean,
    val lockedMessage: String,
    val subtitle: String,
    val heroTitle: String,
    val heroTime: String,
    val progressBadge: String,
    val epochDays: Long,
    val slots: List<PrayerWidgetSlotTexts>,
) {
    companion object {
        suspend fun of(state: PrayerWidgetState, text: AppText): PrayerWidgetTexts {
            val title = text.get(Res.string.widget_prayer_title)
            if (state.locked) {
                return PrayerWidgetTexts(
                    title = title,
                    locked = true,
                    lockedMessage = text.get(Res.string.widget_locked),
                    subtitle = "",
                    heroTitle = "",
                    heroTime = "",
                    progressBadge = "",
                    epochDays = state.date.toEpochDays(),
                    slots = emptyList(),
                )
            }
            val isAr = text.languageTag().lowercase().startsWith("ar")
            val city = if (isAr) state.cityNameAr else state.cityNameEn
            val hijri = hijriText(state.date, text)
            val subtitle = listOfNotNull(city.ifBlank { null }, hijri.ifBlank { null }).joinToString(" · ")
            val next = state.next
            val heroTitle = when {
                state.prayedCount >= state.obligatoryCount -> text.get(Res.string.widget_prayer_all_done)
                next != null -> TodayWidgetTexts.prayerName(next.prayer, text)
                else -> title
            }
            val heroTime = if (next != null) TodayWidgetTexts.timeText(next.time, text) else ""
            val badge = text.get(
                Res.string.widget_ratio,
                text.number(state.prayedCount.toLong()),
                text.number(state.obligatoryCount.toLong()),
            )
            val slotTexts = state.slots.map { slot ->
                PrayerWidgetSlotTexts(
                    prayer = slot.prayer,
                    name = TodayWidgetTexts.prayerName(slot.prayer, text),
                    time = TodayWidgetTexts.timeText(slot.time, text),
                    prayed = slot.prayed,
                    isNext = slot.isNext,
                )
            }
            return PrayerWidgetTexts(
                title = title,
                locked = false,
                lockedMessage = "",
                subtitle = subtitle,
                heroTitle = heroTitle,
                heroTime = heroTime,
                progressBadge = badge,
                epochDays = state.date.toEpochDays(),
                slots = slotTexts,
            )
        }
    }
}

// --- 2. Water Widget ---

data class WaterWidgetState(
    val date: LocalDate,
    val locked: Boolean,
    val totalMl: Int,
    val goalMl: Int,
    val progress: Float,
    val percent: Int,
    val remainingMl: Int,
    val goalReached: Boolean,
) {
    companion object {
        fun of(date: LocalDate, locked: Boolean, day: WaterDay): WaterWidgetState {
            val safeGoal = day.goalMl.coerceAtLeast(0)
            val progress = if (safeGoal <= 0) 0f else (day.totalMl.toFloat() / safeGoal).coerceIn(0f, 1f)
            val percent = (progress * 100f).toInt().coerceIn(0, 100)
            val remaining = (safeGoal - day.totalMl).coerceAtLeast(0)
            val reached = safeGoal > 0 && day.totalMl >= safeGoal
            return WaterWidgetState(
                date = date,
                locked = locked,
                totalMl = day.totalMl,
                goalMl = safeGoal,
                progress = progress,
                percent = percent,
                remainingMl = remaining,
                goalReached = reached,
            )
        }
    }
}

data class WaterWidgetTexts(
    val title: String,
    val locked: Boolean,
    val lockedMessage: String,
    val amountText: String,
    val goalText: String,
    val statusBadge: String,
    val progress: Float,
    val goalReached: Boolean,
    val add250Label: String,
    val add500Label: String,
) {
    companion object {
        suspend fun of(state: WaterWidgetState, text: AppText): WaterWidgetTexts {
            val title = text.get(Res.string.widget_water_title)
            if (state.locked) {
                return WaterWidgetTexts(
                    title = title,
                    locked = true,
                    lockedMessage = text.get(Res.string.widget_locked),
                    amountText = "",
                    goalText = "",
                    statusBadge = "",
                    progress = 0f,
                    goalReached = false,
                    add250Label = "",
                    add500Label = "",
                )
            }
            val amountText = text.number(state.totalMl.toLong())
            val goalText = if (state.goalReached) {
                text.get(Res.string.widget_water_of, text.number(state.goalMl.toLong()))
            } else {
                text.get(Res.string.widget_water_left, text.number(state.remainingMl.toLong()))
            }
            val badge = if (state.goalReached) {
                text.get(Res.string.widget_water_goal_reached)
            } else {
                text.get(Res.string.widget_percent, text.number(state.percent.toLong()))
            }
            return WaterWidgetTexts(
                title = title,
                locked = false,
                lockedMessage = "",
                amountText = amountText,
                goalText = goalText,
                statusBadge = badge,
                progress = state.progress,
                goalReached = state.goalReached,
                add250Label = text.get(Res.string.widget_water_add_250),
                add500Label = text.get(Res.string.widget_water_add_500),
            )
        }
    }
}

// --- 3. Medicine Widget ---

data class MedicineWidgetDose(
    val medicineId: Long,
    val name: String,
    val dose: String,
    val time: LocalTime,
    val status: DoseStatus,
    val strongAlert: Boolean,
)

data class MedicineWidgetState(
    val date: LocalDate,
    val locked: Boolean,
    val hasMedicines: Boolean,
    val doses: List<MedicineWidgetDose>,
    val takenCount: Int,
    val totalCount: Int,
    val refillCount: Int,
    val allDone: Boolean,
) {
    companion object {
        const val MAX_DOSES = 3

        fun of(date: LocalDate, locked: Boolean, day: MedicineDay): MedicineWidgetState {
            val sorted = day.doses
                .sortedWith(
                    compareBy<app.daylo.feature.medicine.api.PlannedDose> { it.status != DoseStatus.Open }
                        .thenByDescending { it.status == DoseStatus.Open && it.strongAlert }
                        .thenBy { it.time }
                        .thenBy { it.name.lowercase() },
                )
            val taken = day.doses.count { it.status == DoseStatus.Taken }
            val allDone = day.doses.isNotEmpty() && day.doses.all { it.status != DoseStatus.Open }
            return MedicineWidgetState(
                date = date,
                locked = locked,
                hasMedicines = day.hasMedicines,
                doses = sorted.take(MAX_DOSES).map {
                    MedicineWidgetDose(
                        medicineId = it.medicineId,
                        name = it.name,
                        dose = it.dose,
                        time = it.time,
                        status = it.status,
                        strongAlert = it.strongAlert,
                    )
                },
                takenCount = taken,
                totalCount = day.doses.size,
                refillCount = day.refills.size,
                allDone = allDone,
            )
        }
    }
}

data class MedicineWidgetDoseTexts(
    val medicineId: Long,
    val name: String,
    val subtitle: String,
    val hour: Int,
    val minute: Int,
    val isOpen: Boolean,
    val strongAlert: Boolean,
)

data class MedicineWidgetTexts(
    val title: String,
    val locked: Boolean,
    val lockedMessage: String,
    val badge: String,
    val badgeIsAlert: Boolean,
    val emptyMessage: String,
    val takeLabel: String,
    val epochDays: Long,
    val doses: List<MedicineWidgetDoseTexts>,
) {
    companion object {
        suspend fun of(state: MedicineWidgetState, text: AppText): MedicineWidgetTexts {
            val title = text.get(Res.string.widget_medicine_title)
            if (state.locked) {
                return MedicineWidgetTexts(
                    title = title,
                    locked = true,
                    lockedMessage = text.get(Res.string.widget_locked),
                    badge = "",
                    badgeIsAlert = false,
                    emptyMessage = "",
                    takeLabel = "",
                    epochDays = state.date.toEpochDays(),
                    doses = emptyList(),
                )
            }
            val (badge, isAlert) = when {
                state.refillCount > 0 ->
                    text.plural(Res.plurals.widget_refill_alert, state.refillCount, text.number(state.refillCount.toLong())) to true
                state.allDone -> text.get(Res.string.widget_medicine_all_done) to false
                state.totalCount > 0 -> text.get(
                    Res.string.widget_ratio,
                    text.number(state.takenCount.toLong()),
                    text.number(state.totalCount.toLong()),
                ) to false
                else -> "" to false
            }
            val emptyMessage = when {
                state.totalCount == 0 -> text.get(Res.string.widget_medicine_empty)
                state.allDone -> text.get(Res.string.widget_medicine_all_done)
                else -> ""
            }
            val doseTexts = state.doses.map { dose ->
                val timeStr = TodayWidgetTexts.timeText(dose.time, text)
                val subtitle = listOfNotNull(timeStr, dose.dose.ifBlank { null }).joinToString(" · ")
                MedicineWidgetDoseTexts(
                    medicineId = dose.medicineId,
                    name = dose.name,
                    subtitle = subtitle,
                    hour = dose.time.hour,
                    minute = dose.time.minute,
                    isOpen = dose.status == DoseStatus.Open,
                    strongAlert = dose.strongAlert,
                )
            }
            return MedicineWidgetTexts(
                title = title,
                locked = false,
                lockedMessage = "",
                badge = badge,
                badgeIsAlert = isAlert,
                emptyMessage = emptyMessage,
                takeLabel = text.get(Res.string.widget_take_short),
                epochDays = state.date.toEpochDays(),
                doses = doseTexts,
            )
        }
    }
}

// --- 4. Money Widget ---

data class MoneyWidgetBill(
    val billId: Long,
    val name: String,
    val amount: Money,
    val dueDate: LocalDate,
)

data class MoneyWidgetState(
    val date: LocalDate,
    val locked: Boolean,
    val hasBudget: Boolean,
    val safeToday: Money?,
    val cycleSpent: Money,
    val monthTotal: Money,
    val nextBill: MoneyWidgetBill?,
) {
    companion object {
        const val BILLS_AHEAD_DAYS = 7

        fun of(
            date: LocalDate,
            locked: Boolean,
            safe: SafeToSpendGlance?,
            monthTotal: Money,
            bills: List<BillDue>,
        ): MoneyWidgetState {
            val cutoff = date.plus(BILLS_AHEAD_DAYS, DateTimeUnit.DAY)
            val soonest = bills
                .filter { it.dueDate <= cutoff }
                .minByOrNull { it.dueDate }
                ?.let { MoneyWidgetBill(it.billId, it.name, it.amount, it.dueDate) }
            return MoneyWidgetState(
                date = date,
                locked = locked,
                hasBudget = safe != null,
                safeToday = safe?.safeToday,
                cycleSpent = safe?.cycleSpent ?: Money.Zero,
                monthTotal = monthTotal,
                nextBill = soonest,
            )
        }
    }
}

data class MoneyWidgetBillTexts(
    val billId: Long,
    val name: String,
    val detail: String,
)

data class MoneyPresetTexts(
    val piasters: Long,
    val label: String,
    val note: String,
)

data class MoneyWidgetTexts(
    val title: String,
    val locked: Boolean,
    val lockedMessage: String,
    val heroLabel: String,
    val heroAmount: String,
    val spentSubtitle: String,
    val addLabel: String,
    val paidLabel: String,
    val nextBill: MoneyWidgetBillTexts?,
    val presets: List<MoneyPresetTexts>,
) {
    companion object {
        val COFFEE_PRICE = Money.pounds(85)
        val FOOD_PRICE = Money.pounds(150)
        val FUEL_PRICE = Money.pounds(200)

        suspend fun of(state: MoneyWidgetState, text: AppText): MoneyWidgetTexts {
            val title = text.get(Res.string.widget_money_title)
            if (state.locked) {
                return MoneyWidgetTexts(
                    title = title,
                    locked = true,
                    lockedMessage = text.get(Res.string.widget_locked),
                    heroLabel = "",
                    heroAmount = "",
                    spentSubtitle = "",
                    addLabel = "",
                    paidLabel = "",
                    nextBill = null,
                    presets = emptyList(),
                )
            }
            val language = text.languageTag()
            val currency = text.get(Res.string.widget_currency_egp)
            val heroLabel = text.get(
                if (state.hasBudget) Res.string.widget_money_safe_label else Res.string.widget_money_month_label,
            )
            val heroAmount = formatWholeMoney(
                if (state.hasBudget) (state.safeToday ?: Money.Zero) else state.monthTotal,
                currency,
                text,
            )
            val spentSubtitle = if (state.hasBudget) {
                text.get(Res.string.widget_money_cycle_spent, formatWholeMoney(state.cycleSpent, currency, text))
            } else {
                ""
            }
            val billTexts = state.nextBill?.let { bill ->
                val dueStr = DayloFormat.dayMonth(bill.dueDate, language)
                val detail = listOf(
                    formatWholeMoney(bill.amount, currency, text),
                    text.get(Res.string.widget_money_bill_due, dueStr),
                ).joinToString(" · ")
                MoneyWidgetBillTexts(bill.billId, bill.name, detail)
            }
            val presets = listOf(
                MoneyPresetTexts(
                    piasters = COFFEE_PRICE.piasters,
                    label = text.get(Res.string.widget_money_preset_coffee),
                    note = text.get(Res.string.widget_money_note_coffee),
                ),
                MoneyPresetTexts(
                    piasters = FOOD_PRICE.piasters,
                    label = text.get(Res.string.widget_money_preset_food),
                    note = text.get(Res.string.widget_money_note_food),
                ),
                MoneyPresetTexts(
                    piasters = FUEL_PRICE.piasters,
                    label = text.get(Res.string.widget_money_preset_fuel),
                    note = text.get(Res.string.widget_money_note_fuel),
                ),
            )
            return MoneyWidgetTexts(
                title = title,
                locked = false,
                lockedMessage = "",
                heroLabel = heroLabel,
                heroAmount = heroAmount,
                spentSubtitle = spentSubtitle,
                addLabel = text.get(Res.string.widget_add_short),
                paidLabel = text.get(Res.string.widget_paid_short),
                nextBill = billTexts,
                presets = presets,
            )
        }
    }
}

// --- 5. Tasks Widget ---

data class TaskWidgetItem(
    val id: Long,
    val title: String,
    val done: Boolean,
)

data class TasksWidgetState(
    val date: LocalDate,
    val locked: Boolean,
    val tasks: List<TaskWidgetItem>,
    val doneCount: Int,
    val totalCount: Int,
    val focusMinutesToday: Int,
) {
    companion object {
        const val MAX_TASKS = 4

        fun of(
            date: LocalDate,
            locked: Boolean,
            tasks: List<DailyTaskSummary>,
            focusMinutesToday: Int,
        ): TasksWidgetState {
            val sorted = tasks.sortedWith(compareBy<DailyTaskSummary> { it.done }.thenBy { it.id })
            return TasksWidgetState(
                date = date,
                locked = locked,
                tasks = sorted.take(MAX_TASKS).map { TaskWidgetItem(it.id, it.title, it.done) },
                doneCount = tasks.count { it.done },
                totalCount = tasks.size,
                focusMinutesToday = focusMinutesToday.coerceAtLeast(0),
            )
        }
    }
}

data class TasksWidgetTexts(
    val title: String,
    val locked: Boolean,
    val lockedMessage: String,
    val progressBadge: String,
    val focusBadge: String,
    val emptyMessage: String,
    val tasks: List<TaskWidgetItem>,
) {
    companion object {
        suspend fun of(state: TasksWidgetState, text: AppText): TasksWidgetTexts {
            val title = text.get(Res.string.widget_tasks_title)
            if (state.locked) {
                return TasksWidgetTexts(
                    title = title,
                    locked = true,
                    lockedMessage = text.get(Res.string.widget_locked),
                    progressBadge = "",
                    focusBadge = "",
                    emptyMessage = "",
                    tasks = emptyList(),
                )
            }
            val progressBadge = if (state.totalCount > 0) {
                text.get(
                    Res.string.widget_ratio,
                    text.number(state.doneCount.toLong()),
                    text.number(state.totalCount.toLong()),
                )
            } else {
                ""
            }
            val focusBadge = if (state.focusMinutesToday > 0) {
                text.get(Res.string.widget_tasks_focus_min, text.number(state.focusMinutesToday.toLong()))
            } else {
                ""
            }
            val emptyMessage = when {
                state.totalCount == 0 -> text.get(Res.string.widget_tasks_empty)
                state.doneCount == state.totalCount -> text.get(Res.string.widget_tasks_all_done)
                else -> ""
            }
            return TasksWidgetTexts(
                title = title,
                locked = false,
                lockedMessage = "",
                progressBadge = progressBadge,
                focusBadge = focusBadge,
                emptyMessage = emptyMessage,
                tasks = state.tasks,
            )
        }
    }
}

// --- Shared interactive data source & mutation port for all core widgets ---

class CoreWidgetSources(
    private val medicine: MedicineToday,
    private val water: WaterToday,
    private val bills: BillsToday,
    private val prayer: PrayerToday,
    private val expenses: ExpensesToday,
    private val rituals: RitualsToday,
    private val lock: AppLock,
    private val clock: AppClock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observePrayer(): Flow<PrayerWidgetState> = daysTicker(clock).flatMapLatest { date ->
        combine(lock.isOn, prayer.observeDay(date)) { locked, day ->
            PrayerWidgetState.of(date, locked, day)
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeWater(): Flow<WaterWidgetState> = daysTicker(clock).flatMapLatest { date ->
        combine(lock.isOn, water.observeDay(date)) { locked, day ->
            WaterWidgetState.of(date, locked, day)
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMedicine(): Flow<MedicineWidgetState> = daysTicker(clock).flatMapLatest { date ->
        combine(lock.isOn, medicine.observeDay(date)) { locked, day ->
            MedicineWidgetState.of(date, locked, day)
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMoney(): Flow<MoneyWidgetState> = daysTicker(clock).flatMapLatest { date ->
        val month = YearMonth(date.year, date.month)
        val cutoff = date.plus(MoneyWidgetState.BILLS_AHEAD_DAYS, DateTimeUnit.DAY)
        combine(
            lock.isOn,
            expenses.observeSafeToSpend(date),
            expenses.observeMonthTotal(month),
            bills.observeDue(until = cutoff),
        ) { locked, safe, monthTotal, due ->
            MoneyWidgetState.of(date, locked, safe, monthTotal, due)
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeTasks(): Flow<TasksWidgetState> = daysTicker(clock).flatMapLatest { date ->
        combine(
            lock.isOn,
            rituals.observeTasks(date),
            rituals.observeFocusMinutesBetween(date, date),
        ) { locked, tasks, focusMinutes ->
            TasksWidgetState.of(date, locked, tasks, focusMinutes)
        }
    }.distinctUntilChanged()

    suspend fun currentPrayer(): PrayerWidgetState = observePrayer().first()
    suspend fun currentWater(): WaterWidgetState = observeWater().first()
    suspend fun currentMedicine(): MedicineWidgetState = observeMedicine().first()
    suspend fun currentMoney(): MoneyWidgetState = observeMoney().first()
    suspend fun currentTasks(): TasksWidgetState = observeTasks().first()

    suspend fun togglePrayer(epochDays: Long, prayerName: String, prayed: Boolean): Boolean {
        if (lock.isOn.first()) return false
        val name = PrayerName.entries.firstOrNull { it.name == prayerName } ?: return false
        prayer.setPrayed(LocalDate.fromEpochDays(epochDays), name, prayed)
        return true
    }

    suspend fun addWater(amountMl: Int): Boolean {
        if (lock.isOn.first()) return false
        if (amountMl <= 0) return false
        water.add(amountMl)
        return true
    }

    suspend fun takeDose(medicineId: Long, epochDays: Long, hour: Int, minute: Int): Boolean {
        if (lock.isOn.first()) return false
        medicine.markTaken(medicineId, LocalDate.fromEpochDays(epochDays), LocalTime(hour, minute))
        return true
    }

    suspend fun logQuickExpense(piasters: Long, note: String): Boolean {
        if (lock.isOn.first()) return false
        if (piasters <= 0L) return false
        expenses.addQuickExpense(Money(piasters), note, clock.today())
        return true
    }

    suspend fun markBillPaid(billId: Long): Boolean {
        if (lock.isOn.first()) return false
        bills.markPaid(billId)
        return true
    }

    suspend fun toggleTask(taskId: Long, done: Boolean): Boolean {
        if (lock.isOn.first()) return false
        rituals.toggleTask(taskId, done)
        return true
    }
}
