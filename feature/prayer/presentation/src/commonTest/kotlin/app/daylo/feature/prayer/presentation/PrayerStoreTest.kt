package app.daylo.feature.prayer.presentation

import app.cash.turbine.test
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.PrayerAlarmDeviceStatus
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.usecase.CompleteAdhkarUseCase
import app.daylo.feature.prayer.domain.usecase.GetPrayerAlarmStatusUseCase
import app.daylo.feature.prayer.domain.usecase.ObserveAdhkarProgressUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerDayUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerSettingsUseCase
import app.daylo.feature.prayer.domain.usecase.ReopenAdhkarUseCase
import app.daylo.feature.prayer.domain.usecase.SetPrayerAlertModeUseCase
import app.daylo.feature.prayer.domain.usecase.ShowAlarmVolumeSliderUseCase
import app.daylo.feature.prayer.domain.usecase.StopPrayerAlarmUseCase
import app.daylo.feature.prayer.domain.usecase.TestPrayerAlertUseCase
import app.daylo.feature.prayer.domain.usecase.TogglePrayerPrayedUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

class PrayerStoreTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 15, 11, 0))
    private val settingsRepo = FakePrayerSettingsRepository()
    private val logRepo = FakePrayerLogRepository()
    private val adhkarRepo = FakeAdhkarProgressRepository()
    private val alarmGateway = FakePrayerAlarmGateway()

    private fun createStore() = PrayerStore(
        clock = clock,
        observePrayerDay = ObservePrayerDayUseCase(settingsRepo, logRepo, clock),
        observeSettings = ObservePrayerSettingsUseCase(settingsRepo),
        togglePrayed = TogglePrayerPrayedUseCase(logRepo),
        setAlertMode = SetPrayerAlertModeUseCase(settingsRepo),
        getAlarmStatus = GetPrayerAlarmStatusUseCase(alarmGateway),
        showAlarmVolume = ShowAlarmVolumeSliderUseCase(alarmGateway),
        testPrayerAlert = TestPrayerAlertUseCase(alarmGateway),
        stopPrayerAlarm = StopPrayerAlarmUseCase(alarmGateway),
        observeAdhkarProgress = ObserveAdhkarProgressUseCase(adhkarRepo),
        completeAdhkar = CompleteAdhkarUseCase(adhkarRepo),
        reopenAdhkar = ReopenAdhkarUseCase(adhkarRepo),
    )

    @Test
    fun loadsTodaySummaryNavigatesDatesAndTogglesPrayed() = runStoreTest {
        val store = createStore().apply { attach(backgroundScope) }
        val today = LocalDate(2026, 12, 15)
        assertEquals(today, store.state.value.selectedDate)
        assertTrue(store.state.value.isToday)
        assertEquals(6, store.state.value.summary?.slots?.size)

        store.effects.test {
            store.onIntent(PrayerIntent.TogglePrayed(PrayerName.Fajr))
            assertEquals(PrayerEffect.PrayedToggled(PrayerName.Fajr, true), awaitItem())
        }
        assertEquals(1, store.state.value.summary?.prayedCount)

        store.onIntent(PrayerIntent.NextDay)
        assertEquals(LocalDate(2026, 12, 16), store.state.value.selectedDate)
        assertFalse(store.state.value.isToday)

        store.onIntent(PrayerIntent.GoToday)
        assertEquals(today, store.state.value.selectedDate)
        assertTrue(store.state.value.isToday)
    }

    @Test
    fun cyclesAlertModesAndTestsSilentBypassTakbeer() = runStoreTest {
        alarmGateway.deviceStatus = PrayerAlarmDeviceStatus(
            alarmVolumePercent = 0,
            isRingerSilent = true,
            notificationsAllowed = true,
            canScheduleExactAlarms = true,
        )
        val store = createStore().apply { attach(backgroundScope) }
        assertEquals(0, store.state.value.alarmStatus?.alarmVolumePercent)

        store.onIntent(PrayerIntent.OpenAlarmVolume)
        assertEquals(1, alarmGateway.volumeShownCount)

        store.effects.test {
            store.onIntent(PrayerIntent.CycleAlertMode(PrayerName.Dhuhr))
            assertEquals(PrayerEffect.AlertModeChanged(PrayerName.Dhuhr, PrayerAlertMode.Normal), awaitItem())

            store.onIntent(PrayerIntent.CycleAlertMode(PrayerName.Dhuhr))
            assertEquals(PrayerEffect.AlertModeChanged(PrayerName.Dhuhr, PrayerAlertMode.Off), awaitItem())

            store.onIntent(PrayerIntent.CycleAlertMode(PrayerName.Dhuhr))
            assertEquals(PrayerEffect.AlertModeChanged(PrayerName.Dhuhr, PrayerAlertMode.AlarmBypassSilent), awaitItem())

            store.onIntent(PrayerIntent.TestTakbeer("Title", "Body", "Stop"))
            assertEquals(PrayerEffect.TestAlertStarted, awaitItem())
        }

        assertTrue(store.state.value.testingAlert)
        assertEquals(Triple("Title", "Body", PrayerSoundChoice.Takbeer), alarmGateway.testCalls.single())

        store.onIntent(PrayerIntent.StopAlert)
        assertFalse(store.state.value.testingAlert)
        assertEquals(1, alarmGateway.stopCount)
    }

    @Test
    fun adhkarDeckCountsAndAutoAdvances() = runStoreTest {
        val store = createStore().apply { attach(backgroundScope) }
        store.onIntent(PrayerIntent.SelectAdhkarCollection(AdhkarCollection.PostPrayer))
        assertEquals(0, store.state.value.adhkarIndex)
        assertEquals(0, store.state.value.adhkarCount)

        // First post-prayer dhikr (Astaghfirullah) has targetCount = 3
        store.onIntent(PrayerIntent.TapDhikr)
        assertEquals(1, store.state.value.adhkarCount)
        store.onIntent(PrayerIntent.TapDhikr)
        assertEquals(2, store.state.value.adhkarCount)
        store.onIntent(PrayerIntent.TapDhikr)
        // Auto-advances to next dhikr and resets count
        assertEquals(1, store.state.value.adhkarIndex)
        assertEquals(0, store.state.value.adhkarCount)
    }

    @Test
    fun completingMorningHidesItAndReopenRestoresIt() = runStoreTest {
        val store = createStore().apply { attach(backgroundScope) }
        store.effects.test {
            store.onIntent(PrayerIntent.SelectAdhkarCollection(AdhkarCollection.Morning))
            store.onIntent(PrayerIntent.CompleteCurrentAdhkar)
            assertEquals(PrayerEffect.AdhkarCompleted(AdhkarCollection.Morning, null), awaitItem())
            assertTrue(AdhkarCollection.Morning !in store.state.value.visibleAdhkarCollections)
            assertTrue(store.state.value.adhkarProgress?.morningDone == true)

            store.onIntent(PrayerIntent.ReopenAdhkar(AdhkarCollection.Morning))
            assertTrue(AdhkarCollection.Morning in store.state.value.visibleAdhkarCollections)
            assertEquals(AdhkarCollection.Morning, store.state.value.adhkarCollection)
        }
    }

    @Test
    fun markingPrayerPrayedSurfacesPostPrayerAndCompletingHidesUntilNextPrayer() = runStoreTest {
        val cairoClock = TestAppClock(LocalDateTime(2026, 12, 15, 8, 0), TimeZone.of("Africa/Cairo"))
        val store = PrayerStore(
            clock = cairoClock,
            observePrayerDay = ObservePrayerDayUseCase(settingsRepo, logRepo, cairoClock),
            observeSettings = ObservePrayerSettingsUseCase(settingsRepo),
            togglePrayed = TogglePrayerPrayedUseCase(logRepo),
            setAlertMode = SetPrayerAlertModeUseCase(settingsRepo),
            getAlarmStatus = GetPrayerAlarmStatusUseCase(alarmGateway),
            showAlarmVolume = ShowAlarmVolumeSliderUseCase(alarmGateway),
            testPrayerAlert = TestPrayerAlertUseCase(alarmGateway),
            stopPrayerAlarm = StopPrayerAlarmUseCase(alarmGateway),
            observeAdhkarProgress = ObserveAdhkarProgressUseCase(adhkarRepo),
            completeAdhkar = CompleteAdhkarUseCase(adhkarRepo),
            reopenAdhkar = ReopenAdhkarUseCase(adhkarRepo),
        ).apply { attach(backgroundScope) }
        store.effects.test {
            // Pray Fajr at 08:00 Cairo (before Dhuhr ~11:56) -> surfaces PostPrayer for Fajr
            store.onIntent(PrayerIntent.TogglePrayed(PrayerName.Fajr))
            assertEquals(PrayerEffect.PrayedToggled(PrayerName.Fajr, true), awaitItem())
            assertEquals(AdhkarCollection.PostPrayer, store.state.value.adhkarCollection)
            assertEquals(PrayerName.Fajr, store.state.value.pendingPostPrayer)

            // Complete Fajr's post-prayer adhkar -> hides PostPrayer until Dhuhr
            store.onIntent(PrayerIntent.CompleteCurrentAdhkar)
            assertEquals(PrayerEffect.AdhkarCompleted(AdhkarCollection.PostPrayer, PrayerName.Fajr), awaitItem())
            assertTrue(AdhkarCollection.PostPrayer !in store.state.value.visibleAdhkarCollections)

            // Pray Dhuhr -> PostPrayer reappears for Dhuhr!
            store.onIntent(PrayerIntent.TogglePrayed(PrayerName.Dhuhr))
            assertEquals(PrayerEffect.PrayedToggled(PrayerName.Dhuhr, true), awaitItem())
            assertEquals(AdhkarCollection.PostPrayer, store.state.value.adhkarCollection)
            assertEquals(PrayerName.Dhuhr, store.state.value.pendingPostPrayer)
            assertTrue(AdhkarCollection.PostPrayer in store.state.value.visibleAdhkarCollections)
        }
    }
}
