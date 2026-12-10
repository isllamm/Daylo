package app.daylo.feature.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.backup.BackupException
import app.daylo.core.backup.BackupFiles
import app.daylo.core.backup.BackupProblem
import app.daylo.core.backup.BackupService
import app.daylo.core.backup.BackupSettings
import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** What the screen is busy with. Buttons wait while it works. */
enum class BackupWork { Saving, Restoring }

enum class PassphraseError { TooShort, NoMatch }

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
    val restoreError: BackupProblem? = null,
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

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class BackupViewModel(
    private val service: BackupService,
    private val files: BackupFiles,
    private val settings: BackupSettings,
    private val clock: AppClock,
) : MviViewModel<BackupState, BackupIntent, BackupEffect>(BackupState(today = clock.today())) {
    /** The picked file, kept out of the state because it can be large. */
    private var pickedBytes: ByteArray? = null

    init {
        combine(settings.lastBackupAt, settings.monthlyReminder) { last, monthly -> last?.toDate() to monthly }
            .onEach { (last, monthly) -> reduce { copy(lastBackup = last, monthlyReminder = monthly) } }
            .launchIn(viewModelScope)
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
            is BackupIntent.MonthlyReminder -> settings.setMonthlyReminder(intent.on)
            BackupIntent.Back -> send(BackupEffect.Back)
        }
    }

    private suspend fun save(passphrase: String, repeat: String) {
        if (state.value.work != null) return
        val error = when {
            passphrase.length < BackupService.MIN_PASSPHRASE_LENGTH -> PassphraseError.TooShort
            passphrase != repeat -> PassphraseError.NoMatch
            else -> null
        }
        reduce { copy(exportError = error) }
        if (error != null) return

        reduce { copy(work = BackupWork.Saving) }
        try {
            val file = service.export(passphrase)
            val saved = files.save(file, fileName(clock.today()))
            if (saved) {
                settings.setLastBackupAt(clock.now())
                reduce { copy(exportVersion = exportVersion + 1) }
                send(BackupEffect.Saved)
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            send(BackupEffect.SaveFailed)
        } finally {
            reduce { copy(work = null) }
        }
    }

    private suspend fun choose() {
        if (state.value.work != null) return
        val picked = try {
            files.pick()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            send(BackupEffect.OpenFailed)
            return
        } ?: return
        val problem = service.inspect(picked.bytes)
        pickedBytes = if (problem == null) picked.bytes else null
        reduce {
            copy(
                restoreFile = if (problem == null) picked.name else null,
                restoreError = problem,
                restoreVersion = restoreVersion + 1,
            )
        }
    }

    private suspend fun restore(passphrase: String) {
        val bytes = pickedBytes ?: return
        if (state.value.work != null) return
        reduce { copy(work = BackupWork.Restoring, restoreError = null) }
        try {
            val restored = service.restore(bytes, passphrase)
            settings.setLastBackupAt(restored.createdAt)
            pickedBytes = null
            reduce { copy(restoreFile = null, restoreVersion = restoreVersion + 1) }
            send(BackupEffect.Restored(restored.createdAt.toDate()))
        } catch (error: BackupException) {
            // A wrong passphrase can be typed again; any other problem needs another file.
            if (error.problem != BackupProblem.WrongPassphrase) pickedBytes = null
            reduce {
                copy(
                    restoreError = error.problem,
                    restoreFile = if (error.problem == BackupProblem.WrongPassphrase) restoreFile else null,
                )
            }
        } finally {
            reduce { copy(work = null) }
        }
    }

    private fun Instant.toDate(): LocalDate = toLocalDateTime(clock.timeZone()).date

    companion object {
        /** "daylo-backup-2026-12-10"; the ".daylo" ending is added by the save screen. */
        fun fileName(date: LocalDate): String = "daylo-backup-$date"
    }
}
