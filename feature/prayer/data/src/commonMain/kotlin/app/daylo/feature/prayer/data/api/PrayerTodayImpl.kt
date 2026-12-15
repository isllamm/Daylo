package app.daylo.feature.prayer.data.api

import app.daylo.core.common.AppClock
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.api.PrayerToday
import app.daylo.feature.prayer.domain.repository.PrayerLogRepository
import app.daylo.feature.prayer.domain.repository.PrayerSettingsRepository
import app.daylo.feature.prayer.domain.rules.PrayerTimeCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

class PrayerTodayImpl(
    private val settingsRepo: PrayerSettingsRepository,
    private val logRepo: PrayerLogRepository,
    private val clock: AppClock,
) : PrayerToday {
    override fun observeDay(date: LocalDate): Flow<PrayerDaySummary> =
        combine(settingsRepo.settings, logRepo.observePrayed(date)) { settings, prayed ->
            PrayerTimeCalculator.buildSummary(
                date = date,
                now = clock.now(),
                zone = clock.timeZone(),
                settings = settings,
                prayedSet = prayed,
            )
        }

    override suspend fun setPrayed(date: LocalDate, prayer: PrayerName, prayed: Boolean) {
        if (!prayer.isObligatory) return
        logRepo.setPrayed(date, prayer, prayed)
    }
}
