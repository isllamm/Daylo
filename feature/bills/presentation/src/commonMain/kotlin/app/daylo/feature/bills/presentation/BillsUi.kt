package app.daylo.feature.bills.presentation

import androidx.compose.runtime.Composable
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.feature.bills.domain.model.Bill
import app.daylo.feature.bills.domain.model.BillCycle
import app.daylo.feature.bills.domain.rules.BillDates
import app.daylo.feature.bills.presentation.resources.Res
import app.daylo.feature.bills.presentation.resources.bills_every_days
import app.daylo.feature.bills.presentation.resources.bills_in_days
import app.daylo.feature.bills.presentation.resources.bills_monthly
import app.daylo.feature.bills.presentation.resources.bills_overdue_days
import app.daylo.feature.bills.presentation.resources.bills_remind_days_before
import app.daylo.feature.bills.presentation.resources.bills_remind_on_day
import app.daylo.feature.bills.presentation.resources.bills_today
import app.daylo.feature.bills.presentation.resources.bills_tomorrow
import app.daylo.feature.bills.presentation.resources.bills_weekly
import app.daylo.feature.bills.presentation.resources.bills_yearly
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** "Monthly", "Every 10 days"... */
@Composable
internal fun cycleText(cycle: BillCycle, everyDays: Int): String = when (cycle) {
    BillCycle.Weekly -> stringResource(Res.string.bills_weekly)
    BillCycle.Monthly -> stringResource(Res.string.bills_monthly)
    BillCycle.Yearly -> stringResource(Res.string.bills_yearly)
    BillCycle.EveryDays -> pluralStringResource(Res.plurals.bills_every_days, everyDays, LocalDayloNumbers.current(everyDays.toLong()))
}

@Composable
internal fun Bill.cycleText(): String = cycleText(cycle, everyDays)

/** "Today", "Tomorrow", "In 5 days" or "3 days late". */
@Composable
internal fun dueText(today: LocalDate, due: LocalDate): String {
    val numbers = LocalDayloNumbers.current
    return when (val days = BillDates.daysLeft(today, due)) {
        0 -> stringResource(Res.string.bills_today)
        1 -> stringResource(Res.string.bills_tomorrow)
        in 2..Int.MAX_VALUE -> pluralStringResource(Res.plurals.bills_in_days, days, numbers(days.toLong()))
        else -> pluralStringResource(Res.plurals.bills_overdue_days, -days, numbers((-days).toLong()))
    }
}

/** "On the day" or "2 days before". */
@Composable
internal fun remindText(daysBefore: Int): String =
    if (daysBefore == 0) {
        stringResource(Res.string.bills_remind_on_day)
    } else {
        pluralStringResource(Res.plurals.bills_remind_days_before, daysBefore, LocalDayloNumbers.current(daysBefore.toLong()))
    }

/** Due within three days, or late: worth a color. */
internal fun isSoon(today: LocalDate, due: LocalDate): Boolean = BillDates.daysLeft(today, due) <= 3
