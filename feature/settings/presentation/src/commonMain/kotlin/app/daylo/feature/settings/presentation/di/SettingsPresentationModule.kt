package app.daylo.feature.settings.presentation.di

import app.daylo.core.reminders.ReminderSource
import app.daylo.feature.settings.domain.repository.TestReminderGateway
import app.daylo.feature.settings.domain.usecase.SendTestReminderUseCase
import app.daylo.feature.settings.presentation.SettingsStore
import app.daylo.feature.settings.presentation.SettingsViewModel
import app.daylo.feature.settings.presentation.ai.AiSettingsStore
import app.daylo.feature.settings.presentation.ai.AiSettingsViewModel
import app.daylo.feature.settings.presentation.backup.BackupStore
import app.daylo.feature.settings.presentation.backup.BackupViewModel
import app.daylo.feature.settings.presentation.reminders.BackupReminderSource
import app.daylo.feature.settings.presentation.reminders.EngineTestReminder
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val settingsPresentationModule = module {
    single<TestReminderGateway> { EngineTestReminder(get(), get(), get()) }
    factory { SendTestReminderUseCase(get()) }
    single { BackupReminderSource(get(), get(), get()) } bind ReminderSource::class

    factory {
        SettingsStore(
            observeSettings = get(),
            changeLanguage = get(),
            changeTheme = get(),
            observeAppLock = get(),
            toggleAppLock = get(),
            observeLastBackupAt = get(),
            observeAiSettings = get(),
            checkDevicePermissions = get(),
            requestNotifications = get(),
            openNotificationSettings = get(),
            openBatterySettings = get(),
            sendTestReminder = get(),
            clock = get(),
        )
    }
    viewModel { SettingsViewModel(get()) }

    factory {
        BackupStore(
            observePreferences = get(),
            setMonthlyReminder = get(),
            exportBackup = get(),
            pickBackupFile = get(),
            restoreBackup = get(),
            clock = get(),
        )
    }
    viewModel { BackupViewModel(get()) }

    factory {
        AiSettingsStore(
            observeAiSettings = get(),
            setAiEnabled = get(),
            saveAiApiKey = get(),
            clearAiApiKey = get(),
            setAiModel = get(),
            setAiScopeEnabled = get(),
            testAiConnection = get(),
        )
    }
    viewModel { AiSettingsViewModel(get()) }
}
