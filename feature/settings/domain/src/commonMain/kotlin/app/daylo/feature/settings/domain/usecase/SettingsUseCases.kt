package app.daylo.feature.settings.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppSettings
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.core.common.today
import app.daylo.feature.settings.domain.model.AiModelChoice
import app.daylo.feature.settings.domain.model.AiPrivacyScope
import app.daylo.feature.settings.domain.model.AiSettingsSnapshot
import app.daylo.feature.settings.domain.model.AiTestOutcome
import app.daylo.feature.settings.domain.model.AppLockOutcome
import app.daylo.feature.settings.domain.model.BackupCheckException
import app.daylo.feature.settings.domain.model.BackupPreferences
import app.daylo.feature.settings.domain.model.DevicePermissionsStatus
import app.daylo.feature.settings.domain.model.ExportBackupOutcome
import app.daylo.feature.settings.domain.model.PickBackupOutcome
import app.daylo.feature.settings.domain.model.RestoreBackupOutcome
import app.daylo.feature.settings.domain.repository.AiSettingsGateway
import app.daylo.feature.settings.domain.repository.AppLockGateway
import app.daylo.feature.settings.domain.repository.BackupGateway
import app.daylo.feature.settings.domain.repository.DevicePermissionsGateway
import app.daylo.feature.settings.domain.repository.TestReminderGateway
import app.daylo.feature.settings.domain.rules.BackupRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Instant

class ObserveSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = repository.settings
}

class ChangeLanguageUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(language: AppLanguage) = repository.setLanguage(language)
}

class ChangeThemeUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(theme: AppTheme) = repository.setTheme(theme)
}

class ObserveAppLockUseCase(private val gateway: AppLockGateway) {
    operator fun invoke(): Flow<Boolean> = gateway.isOn
}

class ToggleAppLockUseCase(private val gateway: AppLockGateway) {
    suspend operator fun invoke(on: Boolean): AppLockOutcome = gateway.turnOn(on)
}

class ObserveLastBackupAtUseCase(private val gateway: BackupGateway) {
    operator fun invoke(): Flow<Instant?> = gateway.lastBackupAt
}

class ObserveBackupPreferencesUseCase(private val gateway: BackupGateway) {
    operator fun invoke(): Flow<BackupPreferences> =
        combine(gateway.lastBackupAt, gateway.monthlyReminder) { last, monthly ->
            BackupPreferences(lastBackupAt = last, monthlyReminder = monthly)
        }
}

class SetMonthlyBackupReminderUseCase(private val gateway: BackupGateway) {
    suspend operator fun invoke(on: Boolean) = gateway.setMonthlyReminder(on)
}

class ExportBackupUseCase(
    private val gateway: BackupGateway,
    private val clock: AppClock,
) {
    suspend operator fun invoke(passphrase: String): ExportBackupOutcome {
        return try {
            val file = gateway.export(passphrase)
            val saved = gateway.saveFile(file, BackupRules.fileName(clock.today()))
            if (saved) {
                gateway.setLastBackupAt(clock.now())
                ExportBackupOutcome.Saved
            } else {
                ExportBackupOutcome.Cancelled
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            ExportBackupOutcome.Failed
        }
    }
}

class PickBackupFileUseCase(private val gateway: BackupGateway) {
    suspend operator fun invoke(): PickBackupOutcome {
        val picked = try {
            gateway.pickFile()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            return PickBackupOutcome.OpenFailed
        } ?: return PickBackupOutcome.NothingPicked

        val problem = gateway.inspect(picked.bytes)
        return if (problem == null) {
            PickBackupOutcome.Ready(picked.name, picked.bytes)
        } else {
            PickBackupOutcome.Invalid(problem)
        }
    }
}

class RestoreBackupUseCase(private val gateway: BackupGateway) {
    suspend operator fun invoke(bytes: ByteArray, passphrase: String): RestoreBackupOutcome {
        return try {
            val restored = gateway.restore(bytes, passphrase)
            gateway.setLastBackupAt(restored.createdAt)
            RestoreBackupOutcome.Restored(restored.createdAt)
        } catch (error: BackupCheckException) {
            RestoreBackupOutcome.Failed(error.reason)
        }
    }
}

class CheckDevicePermissionsUseCase(private val gateway: DevicePermissionsGateway) {
    suspend operator fun invoke(): DevicePermissionsStatus = DevicePermissionsStatus(
        notificationsAllowed = gateway.notificationsAllowed(),
        batterySupported = gateway.batterySupported,
        batteryUnrestricted = gateway.batteryUnrestricted(),
    )
}

class RequestNotificationsUseCase(private val gateway: DevicePermissionsGateway) {
    suspend operator fun invoke(openSettingsIfBlocked: Boolean = true): Boolean =
        gateway.requestNotifications(openSettingsIfBlocked)
}

class OpenNotificationSettingsUseCase(private val gateway: DevicePermissionsGateway) {
    operator fun invoke() = gateway.openNotificationSettings()
}

class OpenBatterySettingsUseCase(private val gateway: DevicePermissionsGateway) {
    operator fun invoke() = gateway.openBatterySettings()
}

class SendTestReminderUseCase(private val gateway: TestReminderGateway) {
    suspend operator fun invoke() = gateway.send()
}

class ObserveAiSettingsUseCase(private val gateway: AiSettingsGateway) {
    operator fun invoke(): Flow<AiSettingsSnapshot> = gateway.observe()
}

class SetAiEnabledUseCase(private val gateway: AiSettingsGateway) {
    suspend operator fun invoke(enabled: Boolean) = gateway.setEnabled(enabled)
}

class SaveAiApiKeyUseCase(private val gateway: AiSettingsGateway) {
    suspend operator fun invoke(rawKey: String) = gateway.saveApiKey(rawKey)
}

class ClearAiApiKeyUseCase(private val gateway: AiSettingsGateway) {
    suspend operator fun invoke() = gateway.clearApiKey()
}

class SetAiModelUseCase(private val gateway: AiSettingsGateway) {
    suspend operator fun invoke(model: AiModelChoice) = gateway.setModel(model)
}

class SetAiScopeEnabledUseCase(private val gateway: AiSettingsGateway) {
    suspend operator fun invoke(scope: AiPrivacyScope, enabled: Boolean) = gateway.setScopeEnabled(scope, enabled)
}

class TestAiConnectionUseCase(private val gateway: AiSettingsGateway) {
    suspend operator fun invoke(): AiTestOutcome = gateway.testConnection()
}
