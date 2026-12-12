package app.daylo.feature.settings.presentation.backup

import app.cash.turbine.test
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.settings.domain.model.BackupFailureReason
import app.daylo.feature.settings.domain.model.PassphraseError
import app.daylo.feature.settings.domain.model.PickedBackupFile
import app.daylo.feature.settings.domain.usecase.ExportBackupUseCase
import app.daylo.feature.settings.domain.usecase.ObserveBackupPreferencesUseCase
import app.daylo.feature.settings.domain.usecase.PickBackupFileUseCase
import app.daylo.feature.settings.domain.usecase.RestoreBackupUseCase
import app.daylo.feature.settings.domain.usecase.SetMonthlyBackupReminderUseCase
import app.daylo.feature.settings.presentation.FakeBackupGateway
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupStoreTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 21, 0))
    private val gateway = FakeBackupGateway()

    private fun store() = BackupStore(
        observePreferences = ObserveBackupPreferencesUseCase(gateway),
        setMonthlyReminder = SetMonthlyBackupReminderUseCase(gateway),
        exportBackup = ExportBackupUseCase(gateway, clock),
        pickBackupFile = PickBackupFileUseCase(gateway),
        restoreBackup = RestoreBackupUseCase(gateway),
        clock = clock,
    )

    @Test
    fun shortOrDifferentPassphrasesAreRefusedBeforeAnythingIsLocked() = runStoreTest {
        val store = store().apply { attach(backgroundScope) }
        store.onIntent(BackupIntent.Save("short", "short"))
        assertEquals(PassphraseError.TooShort, store.state.value.exportError)
        store.onIntent(BackupIntent.Save("long enough one", "long enough two"))
        assertEquals(PassphraseError.NoMatch, store.state.value.exportError)
        assertEquals(emptyList(), gateway.exported)
    }

    @Test
    fun savingLocksWritesTheFileAndRemembersTheDate() = runStoreTest {
        val store = store().apply { attach(backgroundScope) }
        store.effects.test {
            store.onIntent(BackupIntent.Save("long enough", "long enough"))
            assertEquals(BackupEffect.Saved, awaitItem())
        }
        assertEquals(listOf("long enough"), gateway.exported)
        assertEquals("daylo-backup-2026-12-10", gateway.savedName)
        assertEquals(clock.instant, gateway.lastBackupAt.value)
        assertEquals(LocalDate(2026, 12, 10), store.state.value.lastBackup)
        assertEquals(1, store.state.value.exportVersion)
        assertNull(store.state.value.work)
    }

    @Test
    fun cancellingTheSaveScreenChangesNothing() = runStoreTest {
        gateway.saveAnswer = false
        val store = store().apply { attach(backgroundScope) }
        store.onIntent(BackupIntent.Save("long enough", "long enough"))
        assertNull(gateway.lastBackupAt.value)
        assertEquals(0, store.state.value.exportVersion)
    }

    @Test
    fun aFailedSaveSaysSo() = runStoreTest {
        gateway.saveFails = true
        val store = store().apply { attach(backgroundScope) }
        store.effects.test {
            store.onIntent(BackupIntent.Save("long enough", "long enough"))
            assertEquals(BackupEffect.SaveFailed, awaitItem())
        }
        assertNull(store.state.value.work)
    }

    @Test
    fun pickingSomethingElseShowsTheProblemRightAway() = runStoreTest {
        gateway.picked = PickedBackupFile("photo.jpg", byteArrayOf(1, 2, 3))
        gateway.inspectAnswer = BackupFailureReason.NotABackup
        val store = store().apply { attach(backgroundScope) }
        store.onIntent(BackupIntent.ChooseFile)
        assertNull(store.state.value.restoreFile)
        assertEquals(BackupFailureReason.NotABackup, store.state.value.restoreError)
    }

    @Test
    fun aWrongPassphraseCanBeTypedAgain() = runStoreTest {
        gateway.picked = PickedBackupFile("daylo-backup-2026-12-01.daylo", byteArrayOf(9))
        gateway.restorePassphrase = "the right one"
        val store = store().apply { attach(backgroundScope) }
        store.onIntent(BackupIntent.ChooseFile)
        assertEquals("daylo-backup-2026-12-01.daylo", store.state.value.restoreFile)

        store.onIntent(BackupIntent.Restore("a wrong one"))
        assertEquals(BackupFailureReason.WrongPassphrase, store.state.value.restoreError)
        assertEquals("daylo-backup-2026-12-01.daylo", store.state.value.restoreFile)

        store.effects.test {
            store.onIntent(BackupIntent.Restore("the right one"))
            assertEquals(BackupEffect.Restored(LocalDate(2026, 12, 1)), awaitItem())
        }
        assertNull(store.state.value.restoreFile)
        assertNull(store.state.value.restoreError)
        assertEquals(LocalDate(2026, 12, 1), store.state.value.lastBackup)
    }

    @Test
    fun cancelForgetsThePickedFile() = runStoreTest {
        gateway.picked = PickedBackupFile("a.daylo", byteArrayOf(9))
        val store = store().apply { attach(backgroundScope) }
        store.onIntent(BackupIntent.ChooseFile)
        store.onIntent(BackupIntent.CancelRestore)
        assertNull(store.state.value.restoreFile)
        store.onIntent(BackupIntent.Restore("the right one"))
        assertTrue(gateway.restoredWith.isEmpty())
    }

    @Test
    fun theMonthlyReminderSwitchIsSaved() = runStoreTest {
        val store = store().apply { attach(backgroundScope) }
        store.onIntent(BackupIntent.MonthlyReminder(false))
        assertEquals(false, gateway.monthlyReminder.value)
        assertEquals(false, store.state.value.monthlyReminder)
    }
}
