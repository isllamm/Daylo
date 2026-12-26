package app.daylo.feature.prayer.data.di

import app.daylo.feature.prayer.api.PrayerToday
import app.daylo.feature.prayer.data.api.PrayerTodayImpl
import app.daylo.feature.prayer.data.repository.DataStoreAdhkarProgressRepository
import app.daylo.feature.prayer.data.repository.DataStorePrayerSettingsRepository
import app.daylo.feature.prayer.data.repository.ReminderPrayerAlarmGateway
import app.daylo.feature.prayer.data.repository.RoomPrayerLogRepository
import app.daylo.feature.prayer.domain.repository.AdhkarProgressRepository
import app.daylo.feature.prayer.domain.repository.PrayerAlarmGateway
import app.daylo.feature.prayer.domain.repository.PrayerLogRepository
import app.daylo.feature.prayer.domain.repository.PrayerSettingsRepository
import app.daylo.feature.prayer.domain.usecase.CompleteAdhkarUseCase
import app.daylo.feature.prayer.domain.usecase.GetPrayerAlarmStatusUseCase
import app.daylo.feature.prayer.domain.usecase.ObserveAdhkarProgressUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerDayUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerSettingsUseCase
import app.daylo.feature.prayer.domain.usecase.ReopenAdhkarUseCase
import app.daylo.feature.prayer.domain.usecase.SelectPrayerCityUseCase
import app.daylo.feature.prayer.domain.usecase.SetAsrMethodUseCase
import app.daylo.feature.prayer.domain.usecase.SetCalculationMethodUseCase
import app.daylo.feature.prayer.domain.usecase.SetCustomLocationUseCase
import app.daylo.feature.prayer.domain.usecase.SetPrayerAlertModeUseCase
import app.daylo.feature.prayer.domain.usecase.SetPrayerMinuteOffsetUseCase
import app.daylo.feature.prayer.domain.usecase.SetPrayerSoundUseCase
import app.daylo.feature.prayer.domain.usecase.SetPreReminderMinutesUseCase
import app.daylo.feature.prayer.domain.usecase.ShowAlarmVolumeSliderUseCase
import app.daylo.feature.prayer.domain.usecase.StopPrayerAlarmUseCase
import app.daylo.feature.prayer.domain.usecase.TestPrayerAlertUseCase
import app.daylo.feature.prayer.domain.usecase.TogglePrayerPrayedUseCase
import org.koin.dsl.module

val prayerDataModule = module {
    single<PrayerSettingsRepository> { DataStorePrayerSettingsRepository(get()) }
    single<PrayerLogRepository> { RoomPrayerLogRepository(get(), get()) }
    single<AdhkarProgressRepository> { DataStoreAdhkarProgressRepository(get()) }
    single<PrayerAlarmGateway> { ReminderPrayerAlarmGateway(get(), get(), get()) }
    factory<PrayerToday> { PrayerTodayImpl(get(), get(), get()) }

    factory { ObservePrayerDayUseCase(get(), get(), get()) }
    factory { ObservePrayerSettingsUseCase(get()) }
    factory { SelectPrayerCityUseCase(get()) }
    factory { SetCustomLocationUseCase(get()) }
    factory { SetCalculationMethodUseCase(get()) }
    factory { SetAsrMethodUseCase(get()) }
    factory { SetPrayerSoundUseCase(get()) }
    factory { SetPreReminderMinutesUseCase(get()) }
    factory { SetPrayerAlertModeUseCase(get()) }
    factory { SetPrayerMinuteOffsetUseCase(get()) }
    factory { TogglePrayerPrayedUseCase(get()) }
    factory { GetPrayerAlarmStatusUseCase(get()) }
    factory { ShowAlarmVolumeSliderUseCase(get()) }
    factory { TestPrayerAlertUseCase(get()) }
    factory { StopPrayerAlarmUseCase(get()) }
    factory { ObserveAdhkarProgressUseCase(get()) }
    factory { CompleteAdhkarUseCase(get()) }
    factory { ReopenAdhkarUseCase(get()) }
}
