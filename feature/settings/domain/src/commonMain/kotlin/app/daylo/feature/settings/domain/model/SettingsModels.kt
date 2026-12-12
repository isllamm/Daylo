package app.daylo.feature.settings.domain.model

import kotlin.time.Instant

/** What the backup screen is busy with. Buttons wait while it works. */
enum class BackupWork { Saving, Restoring }

enum class PassphraseError { TooShort, NoMatch }

enum class BackupFailureReason { WrongPassphrase, NotABackup, FromNewerApp, Damaged }

class BackupCheckException(val reason: BackupFailureReason) : Exception()

class PickedBackupFile(val name: String, val bytes: ByteArray)

data class RestoredBackupInfo(val createdAt: Instant, val itemCount: Int)

data class BackupPreferences(
    val lastBackupAt: Instant?,
    val monthlyReminder: Boolean,
)

enum class AppLockOutcome { Ready, NoScreenLock, NotSupported }

data class DevicePermissionsStatus(
    val notificationsAllowed: Boolean,
    val batterySupported: Boolean,
    val batteryUnrestricted: Boolean,
)

sealed interface ExportBackupOutcome {
    data object Saved : ExportBackupOutcome
    data object Cancelled : ExportBackupOutcome
    data object Failed : ExportBackupOutcome
}

sealed interface PickBackupOutcome {
    data object NothingPicked : PickBackupOutcome
    data object OpenFailed : PickBackupOutcome
    data class Invalid(val reason: BackupFailureReason) : PickBackupOutcome
    class Ready(val name: String, val bytes: ByteArray) : PickBackupOutcome
}

sealed interface RestoreBackupOutcome {
    data class Restored(val createdAt: Instant) : RestoreBackupOutcome
    data class Failed(val reason: BackupFailureReason) : RestoreBackupOutcome
}
