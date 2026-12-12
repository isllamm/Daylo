package app.daylo.feature.settings.data.repository

import app.daylo.core.backup.BackupException
import app.daylo.core.backup.BackupFiles
import app.daylo.core.backup.BackupProblem
import app.daylo.core.backup.BackupService
import app.daylo.core.backup.BackupSettings
import app.daylo.core.lock.AppLock
import app.daylo.core.lock.LockSupport
import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.reminders.NotificationAccess
import app.daylo.feature.settings.domain.model.AppLockOutcome
import app.daylo.feature.settings.domain.model.BackupCheckException
import app.daylo.feature.settings.domain.model.BackupFailureReason
import app.daylo.feature.settings.domain.model.PickedBackupFile
import app.daylo.feature.settings.domain.model.RestoredBackupInfo
import app.daylo.feature.settings.domain.repository.AppLockGateway
import app.daylo.feature.settings.domain.repository.BackupGateway
import app.daylo.feature.settings.domain.repository.DevicePermissionsGateway
import kotlinx.coroutines.flow.Flow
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
