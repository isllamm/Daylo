package app.daylo.feature.prayer.presentation

import app.cash.turbine.test
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AsrMethod
import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.usecase.GetPrayerAlarmStatusUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerSettingsUseCase
import app.daylo.feature.prayer.domain.usecase.SelectPrayerCityUseCase
import app.daylo.feature.prayer.domain.usecase.SetAsrMethodUseCase
import app.daylo.feature.prayer.domain.usecase.SetCalculationMethodUseCase
import app.daylo.feature.prayer.domain.usecase.SetPrayerAlertModeUseCase
import app.daylo.feature.prayer.domain.usecase.SetPrayerMinuteOffsetUseCase
import app.daylo.feature.prayer.domain.usecase.SetPrayerSoundUseCase
import app.daylo.feature.prayer.domain.usecase.SetPreReminderMinutesUseCase
import app.daylo.feature.prayer.domain.usecase.ShowAlarmVolumeSliderUseCase
import app.daylo.feature.prayer.domain.usecase.StopPrayerAlarmUseCase
import app.daylo.feature.prayer.domain.usecase.TestPrayerAlertUseCase
import app.daylo.feature.prayer.presentation.settings.PrayerSettingsEffect
import app.daylo.feature.prayer.presentation.settings.PrayerSettingsIntent
import app.daylo.feature.prayer.presentation.settings.PrayerSettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PrayerSettingsStoreTest {
    private val settingsRepo = FakePrayerSettingsRepository()
    private val alarmGateway = FakePrayerAlarmGateway()

    private fun createStore() = PrayerSettingsStore(
        observeSettings = ObservePrayerSettingsUseCase(settingsRepo),
        selectCity = SelectPrayerCityUseCase(settingsRepo),
        setMethod = SetCalculationMethodUseCase(settingsRepo),
        setAsrMethod = SetAsrMethodUseCase(settingsRepo),
        setSound = SetPrayerSoundUseCase(settingsRepo),
        setPreReminder = SetPreReminderMinutesUseCase(settingsRepo),
        setAlertMode = SetPrayerAlertModeUseCase(settingsRepo),
        setMinuteOffset = SetPrayerMinuteOffsetUseCase(settingsRepo),
        getAlarmStatus = GetPrayerAlarmStatusUseCase(alarmGateway),
        showAlarmVolume = ShowAlarmVolumeSliderUseCase(alarmGateway),
        testPrayerAlert = TestPrayerAlertUseCase(alarmGateway),
        stopPrayerAlarm = StopPrayerAlarmUseCase(alarmGateway),
    )

    @Test
    fun searchesCitiesUpdatesMethodsSoundsOffsetsAndPreReminder() = runStoreTest {
        val store = createStore().apply { attach(backgroundScope) }

        store.onIntent(PrayerSettingsIntent.CityQuery("makkah"))
        val makkah = store.state.value.filteredCities.single { it.id == "makkah" }
        assertTrue(store.state.value.filteredCities.isNotEmpty())

        store.effects.test {
            store.onIntent(PrayerSettingsIntent.SelectCity(makkah))
            assertEquals(PrayerSettingsEffect.CitySelected("Makkah", "مكة المكرمة"), awaitItem())
        }
        assertEquals("makkah", store.state.value.settings.cityId)
        assertEquals(CalculationMethod.UmmAlQura, store.state.value.settings.method)

        store.onIntent(PrayerSettingsIntent.SelectAsrMethod(AsrMethod.Hanafi))
        store.onIntent(PrayerSettingsIntent.SelectSound(PrayerSoundChoice.SystemAlarm))
        store.onIntent(PrayerSettingsIntent.SelectPreReminder(10))
        store.onIntent(PrayerSettingsIntent.SelectAlertMode(PrayerName.Asr, PrayerAlertMode.Normal))
        store.onIntent(PrayerSettingsIntent.AdjustOffset(PrayerName.Maghrib, 1))
        store.onIntent(PrayerSettingsIntent.AdjustOffset(PrayerName.Maghrib, 1))

        val updated = store.state.value.settings
        assertEquals(AsrMethod.Hanafi, updated.asrMethod)
        assertEquals(PrayerSoundChoice.SystemAlarm, updated.sound)
        assertEquals(10, updated.preReminderMinutes)
        assertEquals(PrayerAlertMode.Normal, updated.alertModeFor(PrayerName.Asr))
        assertEquals(2, updated.offsetFor(PrayerName.Maghrib))
    }
}
