package app.daylo.core.testing

import app.daylo.core.common.AppClock
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/** A clock that stays where the test puts it. */
class TestAppClock(
    var instant: Instant,
    private val zone: TimeZone = TimeZone.UTC,
) : AppClock {
    constructor(local: LocalDateTime, zone: TimeZone = TimeZone.UTC) : this(local.toInstant(zone), zone)

    override fun now(): Instant = instant
    override fun timeZone(): TimeZone = zone
}
