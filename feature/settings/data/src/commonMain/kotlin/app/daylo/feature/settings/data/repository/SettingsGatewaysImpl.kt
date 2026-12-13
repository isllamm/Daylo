package app.daylo.feature.settings.data.repository

import app.daylo.core.ai.AiClient
import app.daylo.core.ai.AiConfigRepository
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiModel
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiScope
import app.daylo.core.backup.BackupException
import app.daylo.core.backup.BackupFiles
import app.daylo.core.backup.BackupProblem
import app.daylo.core.backup.BackupService
import app.daylo.core.backup.BackupSettings
import app.daylo.core.lock.AppLock
import app.daylo.core.lock.LockSupport
import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.reminders.NotificationAccess
import app.daylo.feature.settings.domain.model.AiModelChoice
import app.daylo.feature.settings.domain.model.AiPrivacyScope
import app.daylo.feature.settings.domain.model.AiSettingsSnapshot
import app.daylo.feature.settings.domain.model.AiTestOutcome
import app.daylo.feature.settings.domain.model.AppLockOutcome
import app.daylo.feature.settings.domain.model.BackupCheckException
import app.daylo.feature.settings.domain.model.BackupFailureReason
import app.daylo.feature.settings.domain.model.PickedBackupFile
import app.daylo.feature.settings.domain.model.RestoredBackupInfo
import app.daylo.feature.settings.domain.repository.AiSettingsGateway
import app.daylo.feature.settings.domain.repository.AppLockGateway
import app.daylo.feature.settings.domain.repository.BackupGateway
import app.daylo.feature.settings.domain.repository.DevicePermissionsGateway
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

class BackupGatewayImpl(
    private val service: BackupService,
    private val files: BackupFiles,
    private val settings: BackupSettings,
) : BackupGateway {
    override val lastBackupAt: Flow<Instant?> = settings.lastBackupAt
    override val monthlyReminder: Flow<Boolean> = settings.monthlyReminder

    override suspend fun setLastBackupAt(at: Instant) = settings.setLastBackupAt(at)

    override suspend fun setMonthlyReminder(on: Boolean) = settings.setMonthlyReminder(on)

    override suspend fun export(passphrase: String): ByteArray = service.export(passphrase)

    override fun inspect(file: ByteArray): BackupFailureReason? = service.inspect(file)?.toDomain()

    override suspend fun restore(file: ByteArray, passphrase: String): RestoredBackupInfo {
        val restored = try {
            service.restore(file, passphrase)
        } catch (error: BackupException) {
            throw BackupCheckException(error.problem.toDomain())
        }
        return RestoredBackupInfo(createdAt = restored.createdAt, itemCount = restored.itemCount)
    }

    override suspend fun saveFile(bytes: ByteArray, suggestedName: String): Boolean = files.save(bytes, suggestedName)

    override suspend fun pickFile(): PickedBackupFile? = files.pick()?.let { PickedBackupFile(it.name, it.bytes) }
}

private fun BackupProblem.toDomain(): BackupFailureReason = when (this) {
    BackupProblem.WrongPassphrase -> BackupFailureReason.WrongPassphrase
    BackupProblem.NotABackup -> BackupFailureReason.NotABackup
    BackupProblem.FromNewerApp -> BackupFailureReason.FromNewerApp
    BackupProblem.Damaged -> BackupFailureReason.Damaged
}

class AppLockGatewayImpl(
    private val appLock: AppLock,
) : AppLockGateway {
    override val isOn: Flow<Boolean> = appLock.isOn

    override suspend fun turnOn(on: Boolean): AppLockOutcome = when (appLock.turnOn(on)) {
        LockSupport.Ready -> AppLockOutcome.Ready
        LockSupport.NoScreenLock -> AppLockOutcome.NoScreenLock
        LockSupport.NotSupported -> AppLockOutcome.NotSupported
    }
}

class DevicePermissionsGatewayImpl(
    private val notifications: NotificationAccess,
    private val battery: BatteryOptimization,
) : DevicePermissionsGateway {
    override val batterySupported: Boolean get() = battery.isSupported

    override suspend fun notificationsAllowed(): Boolean = notifications.isAllowed()

    override suspend fun requestNotifications(openSettingsIfBlocked: Boolean): Boolean =
        notifications.request(openSettingsIfBlocked = openSettingsIfBlocked)

    override fun openNotificationSettings() = notifications.openSettings()

    override fun batteryUnrestricted(): Boolean = battery.isIgnored()

    override fun openBatterySettings() = battery.openSettings()
}

class AiSettingsGatewayImpl(
    private val configRepository: AiConfigRepository,
    private val client: AiClient,
) : AiSettingsGateway {
    override fun observe(): Flow<AiSettingsSnapshot> = configRepository.config.map { cfg ->
        AiSettingsSnapshot(
            enabled = cfg.enabled,
            hasApiKey = cfg.hasApiKey,
            keyHint = cfg.keyHint,
            model = cfg.model.toDomain(),
            allowedScopes = cfg.allowedScopes.mapTo(linkedSetOf()) { it.toDomain() },
        )
    }

    override suspend fun setEnabled(enabled: Boolean) = configRepository.setEnabled(enabled)

    override suspend fun saveApiKey(rawKey: String) = configRepository.saveApiKey(rawKey)

    override suspend fun clearApiKey() = configRepository.clearApiKey()

    override suspend fun setModel(model: AiModelChoice) = configRepository.setModel(model.toCore())

    override suspend fun setScopeEnabled(scope: AiPrivacyScope, enabled: Boolean) =
        configRepository.setScopeEnabled(scope.toCore(), enabled)

    override suspend fun testConnection(): AiTestOutcome = when (val result = client.testConnection()) {
        is AiResult.Success -> AiTestOutcome.Connected
        is AiResult.Failure -> when (result.error) {
            AiError.MissingApiKey -> AiTestOutcome.MissingKey
            AiError.InvalidApiKey -> AiTestOutcome.InvalidKey
            is AiError.RateLimited -> AiTestOutcome.RateLimited
            AiError.Offline -> AiTestOutcome.Offline
            AiError.Timeout -> AiTestOutcome.TimedOut
            AiError.Disabled,
            AiError.BlockedBySafety,
            is AiError.BadRequest,
            is AiError.ServerError,
            AiError.InvalidResponse,
            is AiError.Unknown,
            -> AiTestOutcome.Failed
        }
    }
}

private fun AiModel.toDomain(): AiModelChoice = when (this) {
    AiModel.Hydrogen -> AiModelChoice.Hydrogen
    AiModel.Lite -> AiModelChoice.Lite
}

private fun AiModelChoice.toCore(): AiModel = when (this) {
    AiModelChoice.Hydrogen -> AiModel.Hydrogen
    AiModelChoice.Lite -> AiModel.Lite
}

private fun AiScope.toDomain(): AiPrivacyScope = when (this) {
    AiScope.Medicine -> AiPrivacyScope.Medicine
    AiScope.Water -> AiPrivacyScope.Water
    AiScope.Workout -> AiPrivacyScope.Workout
    AiScope.Expenses -> AiPrivacyScope.Expenses
    AiScope.Bills -> AiPrivacyScope.Bills
    AiScope.Savings -> AiPrivacyScope.Savings
    AiScope.Reading -> AiPrivacyScope.Reading
    AiScope.Notes -> AiPrivacyScope.Notes
}

private fun AiPrivacyScope.toCore(): AiScope = when (this) {
    AiPrivacyScope.Medicine -> AiScope.Medicine
    AiPrivacyScope.Water -> AiScope.Water
    AiPrivacyScope.Workout -> AiScope.Workout
    AiPrivacyScope.Expenses -> AiScope.Expenses
    AiPrivacyScope.Bills -> AiScope.Bills
    AiPrivacyScope.Savings -> AiScope.Savings
    AiPrivacyScope.Reading -> AiScope.Reading
    AiPrivacyScope.Notes -> AiScope.Notes
}
