package app.daylo.feature.settings.presentation.backup

import app.daylo.feature.settings.domain.model.BackupFailureReason
import app.daylo.feature.settings.domain.model.BackupWork
import app.daylo.feature.settings.domain.model.PassphraseError
import kotlinx.datetime.LocalDate

data class BackupState(
    val today: LocalDate,
    val lastBackup: LocalDate? = null,
    val monthlyReminder: Boolean = true,
    val work: BackupWork? = null,
    /** Changes after a backup is saved, so the passphrase boxes empty. */
    val exportVersion: Int = 0,
    val exportError: PassphraseError? = null,
    /** The name of the file picked for restoring; null until one is picked. */
    val restoreFile: String? = null,
    val restoreVersion: Int = 0,
    val restoreError: BackupFailureReason? = null,
)

/** Passphrases travel in intents and are never kept in the state. */
sealed interface BackupIntent {
    data class Save(val passphrase: String, val repeat: String) : BackupIntent
    data object ChooseFile : BackupIntent
    data class Restore(val passphrase: String) : BackupIntent
    data object CancelRestore : BackupIntent
    data class MonthlyReminder(val on: Boolean) : BackupIntent
    data object Back : BackupIntent
}

sealed interface BackupEffect {
    data object Saved : BackupEffect
    data object SaveFailed : BackupEffect
    data object OpenFailed : BackupEffect
    data class Restored(val backupDate: LocalDate) : BackupEffect
    data object Back : BackupEffect
}
