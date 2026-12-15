package app.daylo.feature.prayer.data.repository

import app.daylo.core.common.AppClock
import app.daylo.core.database.prayer.PrayerLogDao
import app.daylo.core.database.prayer.PrayerLogEntity
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.repository.PrayerLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class RoomPrayerLogRepository(
    private val dao: PrayerLogDao,
    private val clock: AppClock,
) : PrayerLogRepository {

    override fun observePrayed(date: LocalDate): Flow<Set<PrayerName>> =
        dao.observeDate(date.toEpochDays()).map { rows -> rows.toPrayerSet() }

    override suspend fun prayedOn(date: LocalDate): Set<PrayerName> =
        dao.forDate(date.toEpochDays()).toPrayerSet()

    override suspend fun setPrayed(date: LocalDate, prayer: PrayerName, prayed: Boolean) {
        if (!prayer.isObligatory) return
        val epochDay = date.toEpochDays()
        if (prayed) {
            dao.insertIgnore(
                PrayerLogEntity(
                    date = epochDay,
                    prayer = prayer.name,
                    prayedAt = clock.now().toEpochMilliseconds(),
                ),
            )
        } else {
            dao.delete(epochDay, prayer.name)
        }
    }

    private fun List<PrayerLogEntity>.toPrayerSet(): Set<PrayerName> =
        mapNotNullTo(linkedSetOf()) { row -> PrayerName.entries.firstOrNull { it.name == row.prayer && it.isObligatory } }
}
