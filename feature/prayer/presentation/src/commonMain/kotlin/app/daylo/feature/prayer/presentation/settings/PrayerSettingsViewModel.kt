package app.daylo.feature.prayer.presentation.settings

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.prayer.domain.rules.EgyptAndArabCities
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class PrayerSettingsStore(
    private val observeSettings: ObservePrayerSettingsUseCase,
    private val selectCity: SelectPrayerCityUseCase,
    private val setMethod: SetCalculationMethodUseCase,
    private val setAsrMethod: SetAsrMethodUseCase,
    private val setSound: SetPrayerSoundUseCase,
    private val setPreReminder: SetPreReminderMinutesUseCase,
    private val setAlertMode: SetPrayerAlertModeUseCase,
    private val setMinuteOffset: SetPrayerMinuteOffsetUseCase,
    private val getAlarmStatus: GetPrayerAlarmStatusUseCase,
    private val showAlarmVolume: ShowAlarmVolumeSliderUseCase,
    private val testPrayerAlert: TestPrayerAlertUseCase,
    private val stopPrayerAlarm: StopPrayerAlarmUseCase,
) : BaseUdfStore<PrayerSettingsState, PrayerSettingsIntent, PrayerSettingsEffect>(PrayerSettingsState()) {

    override fun onStart(scope: CoroutineScope) {
        observeSettings()
            .onEach { settings -> reduce { copy(settings = settings) } }
            .launchIn(scope)
        onIntent(PrayerSettingsIntent.Refresh)
    }

    override suspend fun handle(intent: PrayerSettingsIntent) {
        when (intent) {
            PrayerSettingsIntent.Refresh -> reduce { copy(alarmStatus = getAlarmStatus()) }
            is PrayerSettingsIntent.CityQuery -> {
                reduce {
                    copy(
                        cityQuery = intent.text,
                        filteredCities = EgyptAndArabCities.search(intent.text),
                    )
                }
            }
            is PrayerSettingsIntent.SelectCity -> {
                selectCity(intent.city)
                send(PrayerSettingsEffect.CitySelected(intent.city.nameEn, intent.city.nameAr))
            }
            is PrayerSettingsIntent.SelectMethod -> setMethod(intent.method)
            is PrayerSettingsIntent.SelectAsrMethod -> setAsrMethod(intent.asrMethod)
            is PrayerSettingsIntent.SelectSound -> setSound(intent.sound)
            is PrayerSettingsIntent.SelectPreReminder -> setPreReminder(intent.minutes)
            is PrayerSettingsIntent.SelectAlertMode -> setAlertMode(intent.prayer, intent.mode)
            is PrayerSettingsIntent.AdjustOffset -> {
                val current = state.value.settings.offsetFor(intent.prayer)
                setMinuteOffset(intent.prayer, current + intent.deltaMinutes)
            }
            PrayerSettingsIntent.OpenAlarmVolume -> {
                showAlarmVolume()
                reduce { copy(alarmStatus = getAlarmStatus()) }
            }
            is PrayerSettingsIntent.TestTakbeer -> {
                testPrayerAlert(
                    title = intent.title,
                    body = intent.body,
                    stopLabel = intent.stopLabel,
                    sound = state.value.settings.sound,
                )
                reduce { copy(testingAlert = true, alarmStatus = getAlarmStatus()) }
                send(PrayerSettingsEffect.TestAlertStarted)
            }
            PrayerSettingsIntent.StopAlert -> {
                stopPrayerAlarm()
                reduce { copy(testingAlert = false) }
            }
            PrayerSettingsIntent.Back -> send(PrayerSettingsEffect.Back)
        }
    }
}

class PrayerSettingsViewModel(store: PrayerSettingsStore) :
    UdfViewModel<PrayerSettingsState, PrayerSettingsIntent, PrayerSettingsEffect>(store)
