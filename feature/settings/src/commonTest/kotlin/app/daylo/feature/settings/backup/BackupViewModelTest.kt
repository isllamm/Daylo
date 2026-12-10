package app.daylo.feature.settings.backup

import app.cash.turbine.test
import app.daylo.core.backup.BackupException
import app.daylo.core.backup.BackupFiles
import app.daylo.core.backup.BackupProblem
import app.daylo.core.backup.BackupService
import app.daylo.core.backup.PickedFile
import app.daylo.core.backup.RestoredBackup
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runViewModelTest
import app.daylo.feature.settings.FakeBackupSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class BackupViewModelTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 21, 0))
    private val settings = FakeBackupSettings()
    private val service = FakeBackupService()
    private val files = FakeBackupFiles()

    private fun viewModel() = BackupViewModel(service, files, settings, clock)

    @Test
    fun shortOrDifferentPassphrasesAreRefusedBeforeAnythingIsLocked() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.onIntent(BackupIntent.Save("short", "short"))
        assertEquals(PassphraseError.TooShort, viewModel.state.value.exportError)
        viewModel.onIntent(BackupIntent.Save("long enough one", "long enough two"))
        assertEquals(PassphraseError.NoMatch, viewModel.state.value.exportError)
        assertEquals(emptyList(), service.exported)
    }

    @Test
    fun savingLocksWritesTheFileAndRemembersTheDate() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(BackupIntent.Save("long enough", "long enough"))
            assertEquals(BackupEffect.Saved, awaitItem())
        }
        assertEquals(listOf("long enough"), service.exported)
        assertEquals("daylo-backup-2026-12-10", files.savedName)
        assertEquals(clock.instant, settings.lastBackupAt.value)
        assertEquals(LocalDate(2026, 12, 10), viewModel.state.value.lastBackup)
        assertEquals(1, viewModel.state.value.exportVersion)
        assertNull(viewModel.state.value.work)
    }

    @Test
    fun cancellingTheSaveScreenChangesNothing() = runViewModelTest {
        files.saveAnswer = false
        val viewModel = viewModel()
        viewModel.onIntent(BackupIntent.Save("long enough", "long enough"))
        assertNull(settings.lastBackupAt.value)
        assertEquals(0, viewModel.state.value.exportVersion)
    }

    @Test
    fun aFailedSaveSaysSo() = runViewModelTest {
        files.saveFails = true
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(BackupIntent.Save("long enough", "long enough"))
            assertEquals(BackupEffect.SaveFailed, awaitItem())
        }
        assertNull(viewModel.state.value.work)
    }

    @Test
    fun pickingSomethingElseShowsTheProblemRightAway() = runViewModelTest {
        files.picked = PickedFile("photo.jpg", byteArrayOf(1, 2, 3))
        service.inspectAnswer = BackupProblem.NotABackup
        val viewModel = viewModel()
        viewModel.onIntent(BackupIntent.ChooseFile)
        assertNull(viewModel.state.value.restoreFile)
        assertEquals(BackupProblem.NotABackup, viewModel.state.value.restoreError)
    }

    @Test
    fun aWrongPassphraseCanBeTypedAgain() = runViewModelTest {
        files.picked = PickedFile("daylo-backup-2026-12-01.daylo", byteArrayOf(9))
        service.restorePassphrase = "the right one"
        val viewModel = viewModel()
        viewModel.onIntent(BackupIntent.ChooseFile)
        assertEquals("daylo-backup-2026-12-01.daylo", viewModel.state.value.restoreFile)

        viewModel.onIntent(BackupIntent.Restore("a wrong one"))
        assertEquals(BackupProblem.WrongPassphrase, viewModel.state.value.restoreError)
        assertEquals("daylo-backup-2026-12-01.daylo", viewModel.state.value.restoreFile)

        viewModel.effects.test {
            viewModel.onIntent(BackupIntent.Restore("the right one"))
            assertEquals(BackupEffect.Restored(LocalDate(2026, 12, 1)), awaitItem())
        }
        assertNull(viewModel.state.value.restoreFile)
        assertNull(viewModel.state.value.restoreError)
        assertEquals(LocalDate(2026, 12, 1), viewModel.state.value.lastBackup)
    }

    @Test
    fun cancelForgetsThePickedFile() = runViewModelTest {
        files.picked = PickedFile("a.daylo", byteArrayOf(9))
        val viewModel = viewModel()
        viewModel.onIntent(BackupIntent.ChooseFile)
        viewModel.onIntent(BackupIntent.CancelRestore)
        assertNull(viewModel.state.value.restoreFile)
        viewModel.onIntent(BackupIntent.Restore("the right one"))
        assertTrue(service.restoredWith.isEmpty())
    }

    @Test
    fun theMonthlyReminderSwitchIsSaved() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.onIntent(BackupIntent.MonthlyReminder(false))
        assertEquals(false, settings.monthlyReminder.value)
        assertEquals(false, viewModel.state.value.monthlyReminder)
    }

    private class FakeBackupService : BackupService {
        val exported = mutableListOf<String>()
        val restoredWith = mutableListOf<String>()
        var inspectAnswer: BackupProblem? = null
        var restorePassphrase = "the right one"

        override suspend fun export(passphrase: String): ByteArray {
            exported += passphrase
            return byteArrayOf(1)
        }

        override fun inspect(file: ByteArray): BackupProblem? = inspectAnswer

        override suspend fun restore(file: ByteArray, passphrase: String): RestoredBackup {
            if (passphrase != restorePassphrase) throw BackupException(BackupProblem.WrongPassphrase)
            restoredWith += passphrase
            return RestoredBackup(LocalDateTime(2026, 12, 1, 8, 0).toInstant(TimeZone.UTC), itemCount = 12)
        }
    }

    private class FakeBackupFiles : BackupFiles {
        var saveAnswer = true
        var saveFails = false
        var savedName: String? = null
        var picked: PickedFile? = null

        override suspend fun save(bytes: ByteArray, suggestedName: String): Boolean {
            if (saveFails) error("disk full")
            savedName = suggestedName
            return saveAnswer
        }

        override suspend fun pick(): PickedFile? = picked
    }
}
