package app.daylo.feature.settings.presentation

import app.daylo.feature.settings.domain.model.AppLockOutcome
import app.daylo.feature.settings.domain.model.BackupCheckException
import app.daylo.feature.settings.domain.model.BackupFailureReason
import app.daylo.feature.settings.domain.model.PickedBackupFile
import app.daylo.feature.settings.domain.model.RestoredBackupInfo
import app.daylo.feature.settings.domain.repository.AppLockGateway
import app.daylo.feature.settings.domain.repository.BackupGateway
import app.daylo.feature.settings.domain.repository.DevicePermissionsGateway
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Instant

class FakeBackupGateway(last: Instant? = null, monthly: Boolean = true) : BackupGateway {
    override val lastBackupAt = MutableStateFlow(last)
    override val monthlyReminder = MutableStateFlow(monthly)

    val exported = mutableListOf<String>()
    val restoredWith = mutableListOf<String>()
    var inspectAnswer: BackupFailureReason? = null
    var restorePassphrase = "the right one"
    var saveAnswer = true
    var saveFails = false
    var savedName: String? = null
    var picked: PickedBackupFile? = null

    override suspend fun setLastBackupAt(at: Instant) {
        lastBackupAt.value = at
    }

    override suspend fun setMonthlyReminder(on: Boolean) {
        monthlyReminder.value = on
    }

    override suspend fun export(passphrase: String): ByteArray {
        exported += passphrase
        return byteArrayOf(1)
    }

    override fun inspect(file: ByteArray): BackupFailureReason? = inspectAnswer

    override suspend fun restore(file: ByteArray, passphrase: String): RestoredBackupInfo {
        if (passphrase != restorePassphrase) throw BackupCheckException(BackupFailureReason.WrongPassphrase)
        restoredWith += passphrase
        return RestoredBackupInfo(LocalDateTime(2026, 12, 1, 8, 0).toInstant(TimeZone.UTC), itemCount = 12)
    }

    override suspend fun saveFile(bytes: ByteArray, suggestedName: String): Boolean {
        if (saveFails) error("disk full")
        savedName = suggestedName
        return saveAnswer
    }

    override suspend fun pickFile(): PickedBackupFile? = picked
}

class FakeAppLockGateway : AppLockGateway {
    override val isOn = MutableStateFlow(false)
    var outcome = AppLockOutcome.Ready

    override suspend fun turnOn(on: Boolean): AppLockOutcome {
        if (outcome == AppLockOutcome.Ready) isOn.value = on
        return outcome
    }
}

class FakeDevicePermissionsGateway(
    var allowed: Boolean = true,
    override var batterySupported: Boolean = false,
    var unrestricted: Boolean = true,
) : DevicePermissionsGateway {
    override suspend fun notificationsAllowed(): Boolean = allowed

    override suspend fun requestNotifications(openSettingsIfBlocked: Boolean): Boolean {
        allowed = true
        return true
    }

    override fun openNotificationSettings() = Unit

    override fun batteryUnrestricted(): Boolean = unrestricted

    override fun openBatterySettings() = Unit
}
