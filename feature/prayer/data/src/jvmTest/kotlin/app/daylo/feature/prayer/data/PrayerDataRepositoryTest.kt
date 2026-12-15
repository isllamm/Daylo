package app.daylo.feature.prayer.data

import androidx.room3.Room
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.buildDayloDatabase
import app.daylo.core.datastore.SETTINGS_FILE_NAME
import app.daylo.core.datastore.SettingsFile
import app.daylo.core.datastore.createSettingsDataStore
import app.daylo.core.testing.TestAppClock
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.data.repository.DataStorePrayerSettingsRepository
import app.daylo.feature.prayer.data.repository.RoomPrayerLogRepository
import app.daylo.feature.prayer.domain.model.AsrMethod
import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.rules.EgyptAndArabCities
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class PrayerDataRepositoryTest {
    @Test
    fun dataStoreSettingsDefaultToCairoSilentBypassTakbeerAndRoundTripUpdates() = runTest {
        val dir = Files.createTempDirectory("daylo-prayer-prefs").toFile().apply { deleteOnExit() }
        val store = createSettingsDataStore(SettingsFile(dir.resolve(SETTINGS_FILE_NAME).absolutePath))
        val repo = DataStorePrayerSettingsRepository(store)

        val initial = repo.settings.first()
        assertEquals(EgyptAndArabCities.CAIRO_ID, initial.cityId)
        assertEquals(CalculationMethod.Egyptian, initial.method)
        assertEquals(AsrMethod.Standard, initial.asrMethod)
        assertEquals(PrayerSoundChoice.Takbeer, initial.sound)
        assertEquals(PrayerAlertMode.AlarmBypassSilent, initial.alertModeFor(PrayerName.Fajr))
        assertEquals(PrayerAlertMode.Off, initial.alertModeFor(PrayerName.Sunrise))

        repo.update {
            it.copy(
                cityId = "alexandria",
                latitude = 31.2001,
                longitude = 29.9187,
                asrMethod = AsrMethod.Hanafi,
                sound = PrayerSoundChoice.SystemAlarm,
                preReminderMinutes = 10,
                alertModes = it.alertModes + (PrayerName.Dhuhr to PrayerAlertMode.Normal),
                minuteOffsets = mapOf(PrayerName.Maghrib to 3),
            )
        }

        val updated = repo.settings.first()
        assertEquals("alexandria", updated.cityId)
        assertEquals(AsrMethod.Hanafi, updated.asrMethod)
        assertEquals(PrayerSoundChoice.SystemAlarm, updated.sound)
        assertEquals(10, updated.preReminderMinutes)
        assertEquals(PrayerAlertMode.Normal, updated.alertModeFor(PrayerName.Dhuhr))
        assertEquals(3, updated.offsetFor(PrayerName.Maghrib))
    }

    @Test
    fun roomPrayerLogPersistsObligatoryPrayersIdempotentlyAndDeletes() = runTest {
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)
        try {
            val clock = TestAppClock(LocalDateTime(2026, 12, 15, 12, 15))
            val repo = RoomPrayerLogRepository(db.prayerLogDao(), clock)
            val date = LocalDate(2026, 12, 15)

            repo.setPrayed(date, PrayerName.Fajr, true)
            repo.setPrayed(date, PrayerName.Fajr, true)
            repo.setPrayed(date, PrayerName.Sunrise, true) // Sunrise is informational, ignored
            repo.setPrayed(date, PrayerName.Dhuhr, true)

            val saved = repo.prayedOn(date)
            assertEquals(setOf(PrayerName.Fajr, PrayerName.Dhuhr), saved)

            repo.setPrayed(date, PrayerName.Fajr, false)
            assertEquals(setOf(PrayerName.Dhuhr), repo.observePrayed(date).first())
            assertTrue(db.prayerLogDao().forDate(date.toEpochDays()).size == 1)
        } finally {
            db.close()
        }
    }
}
