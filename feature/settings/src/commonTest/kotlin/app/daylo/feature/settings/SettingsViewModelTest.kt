package app.daylo.feature.settings

import app.cash.turbine.test
import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppSettings
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.lock.AppLock
import app.daylo.core.lock.AppLockSettings
import app.daylo.core.lock.DeviceLock
import app.daylo.core.lock.LockSupport
import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.testing.FakeNotificationAccess
import app.daylo.core.testing.FakeSettingsRepository
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runViewModelTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class SettingsViewModelTest {
    private var testsSent = 0

    private fun viewModel(
        repository: FakeSettingsRepository = FakeSettingsRepository(),
        notifications: FakeNotificationAccess = FakeNotificationAccess(),
    ) = SettingsViewModel(repository, notifications, NoBatterySaving, TestReminder { testsSent++ }, backup, appLock, clock)

    private val backup = FakeBackupSettings()
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))
    private val lockSettings = MemoryLockSettings()
    private val device = FakeDeviceLock()
    private val appLock = AppLock(lockSettings, device, clock)

    @Test
    fun appLockTurnsOnOnlyWhenThePhoneCanAsk() = runViewModelTest {
        val viewModel = viewModel()
        device.support = LockSupport.NoScreenLock
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.AppLock(true))
            assertEquals<SettingsEffect>(SettingsEffect.LockNeedsScreenLock, awaitItem())
        }
        assertEquals(false, viewModel.state.value.appLockOn)

        device.support = LockSupport.Ready
        viewModel.onIntent(SettingsIntent.AppLock(true))
        assertEquals(true, viewModel.state.value.appLockOn)
        assertEquals(false, viewModel.state.value.appLockBusy)

        viewModel.onIntent(SettingsIntent.AppLock(false))
        assertEquals(false, viewModel.state.value.appLockOn)
    }

    private class MemoryLockSettings : AppLockSettings {
        private val on = MutableStateFlow(false)
        override val isOn: Flow<Boolean> = on
        override suspend fun setOn(on: Boolean) {
            this.on.value = on
        }
    }

    private class FakeDeviceLock : DeviceLock {
        var support = LockSupport.Ready
        override suspend fun support(): LockSupport = support
        override suspend fun confirm(): Boolean = true
        override fun hidePreviews(hide: Boolean) = Unit
    }

    @Test
    fun showsTheLastBackupAndOpensBackup() = runViewModelTest {
        val viewModel = viewModel()
        assertEquals(null, viewModel.state.value.lastBackup)
        backup.lastBackupAt.value = LocalDateTime(2026, 12, 3, 22, 0).toInstant(TimeZone.UTC)
        assertEquals(LocalDate(2026, 12, 3), viewModel.state.value.lastBackup)
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.OpenBackup)
            assertEquals(SettingsEffect.OpenBackup, awaitItem())
        }
    }

    @Test
    fun showsSavedSettings() = runViewModelTest {
        val state = viewModel(FakeSettingsRepository(AppSettings(AppLanguage.Arabic, AppTheme.Dark))).state.value
        assertEquals(AppLanguage.Arabic, state.language)
        assertEquals(AppTheme.Dark, state.theme)
        assertEquals(true, state.notificationsAllowed)
    }

    @Test
    fun changingLanguageAndThemeSavesThem() = runViewModelTest {
        val repository = FakeSettingsRepository()
        val viewModel = viewModel(repository)

        viewModel.onIntent(SettingsIntent.ChangeLanguage(AppLanguage.Arabic))
        viewModel.onIntent(SettingsIntent.ChangeTheme(AppTheme.Light))

        assertEquals(AppSettings(AppLanguage.Arabic, AppTheme.Light), repository.settings.value)
        assertEquals(AppLanguage.Arabic, viewModel.state.value.language)
        assertEquals(AppTheme.Light, viewModel.state.value.theme)
    }

    @Test
    fun turnOnAsksForNotifications() = runViewModelTest {
        val notifications = FakeNotificationAccess(allowed = false)
        val viewModel = viewModel(notifications = notifications)
        assertEquals(false, viewModel.state.value.notificationsAllowed)
        viewModel.onIntent(SettingsIntent.TurnOnNotifications)
        assertEquals(true, viewModel.state.value.notificationsAllowed)
    }

    @Test
    fun testReminderIsSentAndConfirmed() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.SendTestReminder)
            assertEquals(SettingsEffect.TestReminderSent, awaitItem())
        }
        assertEquals(1, testsSent)
    }

    @Test
    fun galleryAndBackAreEffects() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.OpenGallery)
            assertEquals(SettingsEffect.OpenGallery, awaitItem())
            viewModel.onIntent(SettingsIntent.Back)
            assertEquals(SettingsEffect.Back, awaitItem())
        }
        assertTrue(!viewModel.state.value.batteryRowShown)
    }

    private object NoBatterySaving : BatteryOptimization {
        override val isSupported = false
        override fun isIgnored() = true
        override fun openSettings() = Unit
    }
}
