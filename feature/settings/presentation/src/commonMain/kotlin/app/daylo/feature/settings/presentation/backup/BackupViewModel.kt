package app.daylo.feature.settings.presentation.backup

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.settings.domain.model.BackupFailureReason
import app.daylo.feature.settings.domain.model.BackupWork
import app.daylo.feature.settings.domain.model.ExportBackupOutcome
import app.daylo.feature.settings.domain.model.PickBackupOutcome
import app.daylo.feature.settings.domain.model.RestoreBackupOutcome
import app.daylo.feature.settings.domain.rules.BackupRules
import app.daylo.feature.settings.domain.usecase.ExportBackupUseCase
import app.daylo.feature.settings.domain.usecase.ObserveBackupPreferencesUseCase
import app.daylo.feature.settings.domain.usecase.PickBackupFileUseCase
import app.daylo.feature.settings.domain.usecase.RestoreBackupUseCase
import app.daylo.feature.settings.domain.usecase.SetMonthlyBackupReminderUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class BackupStore(
    private val observePreferences: ObserveBackupPreferencesUseCase,
    private val setMonthlyReminder: SetMonthlyBackupReminderUseCase,
    private val exportBackup: ExportBackupUseCase,
    private val pickBackupFile: PickBackupFileUseCase,
    private val restoreBackup: RestoreBackupUseCase,
    private val clock: AppClock,
) : BaseUdfStore<BackupState, BackupIntent, BackupEffect>(BackupState(today = clock.today())) {

    /** The picked file, kept out of the state because it can be large. */
    private var pickedBytes: ByteArray? = null

    override fun onStart(scope: CoroutineScope) {
        observePreferences()
            .onEach { prefs ->
                reduce {
                    copy(
                        lastBackup = prefs.lastBackupAt?.toDate(),
                        monthlyReminder = prefs.monthlyReminder,
                    )
                }
            }
            .launchIn(scope)
    }

    override suspend fun handle(intent: BackupIntent) {
        when (intent) {
            is BackupIntent.Save -> save(intent.passphrase, intent.repeat)
            BackupIntent.ChooseFile -> choose()
            is BackupIntent.Restore -> restore(intent.passphrase)
            BackupIntent.CancelRestore -> {
                pickedBytes = null
                reduce { copy(restoreFile = null, restoreError = null) }
            }
            is BackupIntent.MonthlyReminder -> setMonthlyReminder(intent.on)
            BackupIntent.Back -> send(BackupEffect.Back)
        }
    }

    private suspend fun save(passphrase: String, repeat: String) {
        if (state.value.work != null) return
        val error = BackupRules.validatePassphrase(passphrase, repeat)
        reduce { copy(exportError = error) }
        if (error != null) return

        reduce { copy(work = BackupWork.Saving) }
        try {
            when (exportBackup(passphrase)) {
                ExportBackupOutcome.Saved -> {
                    reduce { copy(exportVersion = exportVersion + 1) }
                    send(BackupEffect.Saved)
                }
                ExportBackupOutcome.Cancelled -> Unit
                ExportBackupOutcome.Failed -> send(BackupEffect.SaveFailed)
            }
        } finally {
            reduce { copy(work = null) }
        }
    }

    private suspend fun choose() {
        if (state.value.work != null) return
        when (val outcome = pickBackupFile()) {
            PickBackupOutcome.NothingPicked -> Unit
            PickBackupOutcome.OpenFailed -> send(BackupEffect.OpenFailed)
            is PickBackupOutcome.Invalid -> {
                pickedBytes = null
                reduce {
                    copy(
                        restoreFile = null,
                        restoreError = outcome.reason,
                        restoreVersion = restoreVersion + 1,
                    )
                }
            }
            is PickBackupOutcome.Ready -> {
                pickedBytes = outcome.bytes
                reduce {
                    copy(
                        restoreFile = outcome.name,
                        restoreError = null,
                        restoreVersion = restoreVersion + 1,
                    )
                }
            }
        }
    }

    private suspend fun restore(passphrase: String) {
        val bytes = pickedBytes ?: return
        if (state.value.work != null) return
        reduce { copy(work = BackupWork.Restoring, restoreError = null) }
        try {
            when (val outcome = restoreBackup(bytes, passphrase)) {
                is RestoreBackupOutcome.Restored -> {
                    pickedBytes = null
                    reduce { copy(restoreFile = null, restoreVersion = restoreVersion + 1) }
                    send(BackupEffect.Restored(outcome.createdAt.toDate()))
                }
                is RestoreBackupOutcome.Failed -> {
                    // A wrong passphrase can be typed again; any other problem needs another file.
                    if (outcome.reason != BackupFailureReason.WrongPassphrase) pickedBytes = null
                    reduce {
                        copy(
                            restoreError = outcome.reason,
                            restoreFile = if (outcome.reason == BackupFailureReason.WrongPassphrase) restoreFile else null,
                        )
                    }
                }
            }
        } finally {
            reduce { copy(work = null) }
        }
    }

    private fun Instant.toDate(): LocalDate = toLocalDateTime(clock.timeZone()).date
}

class BackupViewModel(store: BackupStore) :
    UdfViewModel<BackupState, BackupIntent, BackupEffect>(store)
