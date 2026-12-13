package app.daylo.feature.settings.data.di

import app.daylo.feature.settings.data.repository.AiSettingsGatewayImpl
import app.daylo.feature.settings.data.repository.AppLockGatewayImpl
import app.daylo.feature.settings.data.repository.BackupGatewayImpl
import app.daylo.feature.settings.data.repository.DevicePermissionsGatewayImpl
import app.daylo.feature.settings.domain.repository.AiSettingsGateway
import app.daylo.feature.settings.domain.repository.AppLockGateway
import app.daylo.feature.settings.domain.repository.BackupGateway
import app.daylo.feature.settings.domain.repository.DevicePermissionsGateway
import app.daylo.feature.settings.domain.usecase.ChangeLanguageUseCase
import app.daylo.feature.settings.domain.usecase.ChangeThemeUseCase
import app.daylo.feature.settings.domain.usecase.CheckDevicePermissionsUseCase
import app.daylo.feature.settings.domain.usecase.ClearAiApiKeyUseCase
import app.daylo.feature.settings.domain.usecase.ExportBackupUseCase
import app.daylo.feature.settings.domain.usecase.ObserveAiSettingsUseCase
import app.daylo.feature.settings.domain.usecase.ObserveAppLockUseCase
import app.daylo.feature.settings.domain.usecase.ObserveBackupPreferencesUseCase
import app.daylo.feature.settings.domain.usecase.ObserveLastBackupAtUseCase
import app.daylo.feature.settings.domain.usecase.ObserveSettingsUseCase
import app.daylo.feature.settings.domain.usecase.OpenBatterySettingsUseCase
import app.daylo.feature.settings.domain.usecase.OpenNotificationSettingsUseCase
import app.daylo.feature.settings.domain.usecase.PickBackupFileUseCase
import app.daylo.feature.settings.domain.usecase.RequestNotificationsUseCase
import app.daylo.feature.settings.domain.usecase.RestoreBackupUseCase
import app.daylo.feature.settings.domain.usecase.SaveAiApiKeyUseCase
import app.daylo.feature.settings.domain.usecase.SetAiEnabledUseCase
import app.daylo.feature.settings.domain.usecase.SetAiModelUseCase
import app.daylo.feature.settings.domain.usecase.SetAiScopeEnabledUseCase
import app.daylo.feature.settings.domain.usecase.SetMonthlyBackupReminderUseCase
import app.daylo.feature.settings.domain.usecase.TestAiConnectionUseCase
import app.daylo.feature.settings.domain.usecase.ToggleAppLockUseCase
import org.koin.dsl.module

val settingsDataModule = module {
    single<BackupGateway> { BackupGatewayImpl(get(), get(), get()) }
    single<AppLockGateway> { AppLockGatewayImpl(get()) }
    single<DevicePermissionsGateway> { DevicePermissionsGatewayImpl(get(), get()) }
    single<AiSettingsGateway> { AiSettingsGatewayImpl(get(), get()) }

    factory { ObserveSettingsUseCase(get()) }
    factory { ChangeLanguageUseCase(get()) }
    factory { ChangeThemeUseCase(get()) }
    factory { ObserveAppLockUseCase(get()) }
    factory { ToggleAppLockUseCase(get()) }
    factory { ObserveLastBackupAtUseCase(get()) }
    factory { ObserveBackupPreferencesUseCase(get()) }
    factory { SetMonthlyBackupReminderUseCase(get()) }
    factory { ExportBackupUseCase(get(), get()) }
    factory { PickBackupFileUseCase(get()) }
    factory { RestoreBackupUseCase(get()) }
    factory { CheckDevicePermissionsUseCase(get()) }
    factory { RequestNotificationsUseCase(get()) }
    factory { OpenNotificationSettingsUseCase(get()) }
    factory { OpenBatterySettingsUseCase(get()) }
    factory { ObserveAiSettingsUseCase(get()) }
    factory { SetAiEnabledUseCase(get()) }
    factory { SaveAiApiKeyUseCase(get()) }
    factory { ClearAiApiKeyUseCase(get()) }
    factory { SetAiModelUseCase(get()) }
    factory { SetAiScopeEnabledUseCase(get()) }
    factory { TestAiConnectionUseCase(get()) }
}
