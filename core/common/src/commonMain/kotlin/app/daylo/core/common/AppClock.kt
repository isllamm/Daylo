package app.daylo.core.common

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** The only way code asks for "now", so tests can control time. */
interface AppClock {
    fun now(): Instant
    fun timeZone(): TimeZone
}

fun AppClock.localNow(): LocalDateTime = now().toLocalDateTime(timeZone())

fun AppClock.today(): LocalDate = localNow().date

class SystemAppClock : AppClock {
    override fun now(): Instant = Clock.System.now()
    override fun timeZone(): TimeZone = TimeZone.currentSystemDefault()
}
