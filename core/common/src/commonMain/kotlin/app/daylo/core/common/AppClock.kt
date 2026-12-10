package app.daylo.core.common

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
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

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SystemAppClock : AppClock {
    override fun now(): Instant = Clock.System.now()
    override fun timeZone(): TimeZone = TimeZone.currentSystemDefault()
}
