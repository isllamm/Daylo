package app.daylo.feature.water.domain.rules

import app.daylo.core.common.AppClock
import app.daylo.feature.water.domain.model.DayRange
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus

fun AppClock.rangeOf(date: LocalDate): DayRange {
    val zone = timeZone()
    return DayRange(date.atStartOfDayIn(zone), date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone))
}

object WaterAmounts {
    const val GLASS = 250
    const val BOTTLE = 500
}
