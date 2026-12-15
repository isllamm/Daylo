package app.daylo.feature.prayer.presentation

import app.daylo.core.reminders.Attempt
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderSchedule
import app.daylo.core.reminders.ReminderSound
import app.daylo.core.testing.FakeSettingsRepository
import app.daylo.core.testing.TestAppClock
import app.daylo.core.ui.AppText
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSettings
import app.daylo.feature.prayer.domain.usecase.ObservePrayerSettingsUseCase
import app.daylo.feature.prayer.domain.usecase.TogglePrayerPrayedUseCase
import app.daylo.feature.prayer.presentation.reminders.PrayerReminderSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class PrayerReminderSourceTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 15, 7, 0))
    private val settingsRepo = FakePrayerSettingsRepository()
    private val logRepo = FakePrayerLogRepository()
    private val source = PrayerReminderSource(
        observeSettings = ObservePrayerSettingsUseCase(settingsRepo),
        togglePrayed = TogglePrayerPrayedUseCase(logRepo),
        clock = clock,
        text = AppText(FakeSettingsRepository()),
    )

    @Test
    fun producesFourteenDayExactDatesWithTakbeerSilentBypassAndPreReminder() = runTest {
        settingsRepo.update {
            PrayerSettings(
                preReminderMinutes = 10,
                alertModes = mapOf(
                    PrayerName.Fajr to PrayerAlertMode.AlarmBypassSilent,
                    PrayerName.Sunrise to PrayerAlertMode.Off,
                    PrayerName.Dhuhr to PrayerAlertMode.Normal,
                    PrayerName.Asr to PrayerAlertMode.Off,
                    PrayerName.Maghrib to PrayerAlertMode.AlarmBypassSilent,
                    PrayerName.Isha to PrayerAlertMode.Off,
                ),
            )
        }

        val today = LocalDate(2026, 12, 15)
        val rules = source.rules(today)

        val fajr = rules.single { it.key == "prayer:Fajr" }
        assertEquals(ReminderChannel.PrayerAlert, fajr.channel)
        assertEquals(ReminderSound.Takbeer, fajr.sound)
        assertEquals(listOf(ReminderAction.Stop, ReminderAction.Taken, ReminderAction.Snooze), fajr.buttons.map { it.action })
        val fajrSchedule = assertIs<ReminderSchedule.ExactDates>(fajr.schedule)
        assertEquals(14, fajrSchedule.occurrences.size)

        val preFajr = rules.single { it.key == "prayer:pre_Fajr" }
        assertEquals(ReminderChannel.Prayer, preFajr.channel)
        assertEquals(ReminderSound.Default, preFajr.sound)

        val dhuhr = rules.single { it.key == "prayer:Dhuhr" }
        assertEquals(ReminderChannel.Prayer, dhuhr.channel)
        assertEquals(ReminderSound.Default, dhuhr.sound)
        assertEquals(listOf(ReminderAction.Taken, ReminderAction.Snooze), dhuhr.buttons.map { it.action })

        assertNull(rules.firstOrNull { it.key == "prayer:Sunrise" })
        assertNull(rules.firstOrNull { it.key == "prayer:Asr" })
        assertNull(rules.firstOrNull { it.key == "prayer:pre_Asr" })

        val names = source.channelNames()
        assertTrue(ReminderChannel.PrayerAlert in names && ReminderChannel.Prayer in names)

        val fajrOcc = fajrSchedule.occurrences.first()
        val id = ReminderId("prayer:Fajr", fajrOcc, Attempt.First)
        assertTrue(source.isDue(id))
        assertFalse(source.isDue(ReminderId("prayer:Asr", fajrOcc, Attempt.First)))

        source.onAction(id, ReminderAction.Taken)
        assertEquals(setOf(PrayerName.Fajr), logRepo.prayedOn(today))
    }
}
