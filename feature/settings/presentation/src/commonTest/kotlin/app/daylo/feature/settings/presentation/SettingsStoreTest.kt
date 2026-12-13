package app.daylo.feature.settings.presentation

import app.cash.turbine.test
import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppSettings
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.testing.FakeSettingsRepository
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.settings.domain.model.AppLockOutcome
import app.daylo.feature.settings.domain.repository.TestReminderGateway
import app.daylo.feature.settings.domain.usecase.ChangeLanguageUseCase
import app.daylo.feature.settings.domain.usecase.ChangeThemeUseCase
import app.daylo.feature.settings.domain.usecase.CheckDevicePermissionsUseCase
import app.daylo.feature.settings.domain.usecase.ObserveAiSettingsUseCase
import app.daylo.feature.settings.domain.usecase.ObserveAppLockUseCase
import app.daylo.feature.settings.domain.usecase.ObserveLastBackupAtUseCase
import app.daylo.feature.settings.domain.usecase.ObserveSettingsUseCase
import app.daylo.feature.settings.domain.usecase.OpenBatterySettingsUseCase
import app.daylo.feature.settings.domain.usecase.OpenNotificationSettingsUseCase
import app.daylo.feature.settings.domain.usecase.RequestNotificationsUseCase
import app.daylo.feature.settings.domain.usecase.SendTestReminderUseCase
import app.daylo.feature.settings.domain.usecase.ToggleAppLockUseCase
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsStoreTest {
    private var testsSent = 0
    private val backup = FakeBackupGateway()
    private val appLock = FakeAppLockGateway()
    private val ai = FakeAiSettingsGateway()
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))

    private fun store(
        repository: FakeSettingsRepository = FakeSettingsRepository(),
        permissions: FakeDevicePermissionsGateway = FakeDevicePermissionsGateway(),
    ) = SettingsStore(
        observeSettings = ObserveSettingsUseCase(repository),
        changeLanguage = ChangeLanguageUseCase(repository),
        changeTheme = ChangeThemeUseCase(repository),
        observeAppLock = ObserveAppLockUseCase(appLock),
        toggleAppLock = ToggleAppLockUseCase(appLock),
        observeLastBackupAt = ObserveLastBackupAtUseCase(backup),
        observeAiSettings = ObserveAiSettingsUseCase(ai),
        checkDevicePermissions = CheckDevicePermissionsUseCase(permissions),
        requestNotifications = RequestNotificationsUseCase(permissions),
        openNotificationSettings = OpenNotificationSettingsUseCase(permissions),
        openBatterySettings = OpenBatterySettingsUseCase(permissions),
        sendTestReminder = SendTestReminderUseCase(TestReminderGateway { testsSent++ }),
        clock = clock,
    )

    @Test
    fun appLockTurnsOnOnlyWhenThePhoneCanAsk() = runStoreTest {
        val store = store().apply { attach(backgroundScope) }
        appLock.outcome = AppLockOutcome.NoScreenLock
        store.effects.test {
            store.onIntent(SettingsIntent.AppLock(true))
            assertEquals<SettingsEffect>(SettingsEffect.LockNeedsScreenLock, awaitItem())
        }
        assertEquals(false, store.state.value.appLockOn)

        appLock.outcome = AppLockOutcome.Ready
        store.onIntent(SettingsIntent.AppLock(true))
        assertEquals(true, store.state.value.appLockOn)
        assertEquals(false, store.state.value.appLockBusy)

        store.onIntent(SettingsIntent.AppLock(false))
        assertEquals(false, store.state.value.appLockOn)
    }

    @Test
    fun showsTheLastBackupAndOpensBackup() = runStoreTest {
        val store = store().apply { attach(backgroundScope) }
        assertEquals(null, store.state.value.lastBackup)
        backup.lastBackupAt.value = LocalDateTime(2026, 12, 3, 22, 0).toInstant(TimeZone.UTC)
        assertEquals(LocalDate(2026, 12, 3), store.state.value.lastBackup)
        store.effects.test {
            store.onIntent(SettingsIntent.OpenBackup)
            assertEquals(SettingsEffect.OpenBackup, awaitItem())
        }
    }

    @Test
    fun showsSavedSettings() = runStoreTest {
        val store = store(FakeSettingsRepository(AppSettings(AppLanguage.Arabic, AppTheme.Dark))).apply {
            attach(backgroundScope)
        }
        val state = store.state.value
        assertEquals(AppLanguage.Arabic, state.language)
        assertEquals(AppTheme.Dark, state.theme)
        assertEquals(true, state.notificationsAllowed)
    }

    @Test
    fun changingLanguageAndThemeSavesThem() = runStoreTest {
        val repository = FakeSettingsRepository()
        val store = store(repository).apply { attach(backgroundScope) }

        store.onIntent(SettingsIntent.ChangeLanguage(AppLanguage.Arabic))
        store.onIntent(SettingsIntent.ChangeTheme(AppTheme.Light))

        assertEquals(AppSettings(AppLanguage.Arabic, AppTheme.Light), repository.settings.value)
        assertEquals(AppLanguage.Arabic, store.state.value.language)
        assertEquals(AppTheme.Light, store.state.value.theme)
    }

    @Test
    fun turnOnAsksForNotifications() = runStoreTest {
        val permissions = FakeDevicePermissionsGateway(allowed = false)
        val store = store(permissions = permissions).apply { attach(backgroundScope) }
        assertEquals(false, store.state.value.notificationsAllowed)
        store.onIntent(SettingsIntent.TurnOnNotifications)
        assertEquals(true, store.state.value.notificationsAllowed)
    }

    @Test
    fun testReminderIsSentAndConfirmed() = runStoreTest {
        val store = store().apply { attach(backgroundScope) }
        store.effects.test {
            store.onIntent(SettingsIntent.SendTestReminder)
            assertEquals(SettingsEffect.TestReminderSent, awaitItem())
        }
        assertEquals(1, testsSent)
    }

    @Test
    fun galleryAndBackAreEffects() = runStoreTest {
        val store = store().apply { attach(backgroundScope) }
        store.effects.test {
            store.onIntent(SettingsIntent.OpenGallery)
            assertEquals(SettingsEffect.OpenGallery, awaitItem())
            store.onIntent(SettingsIntent.Back)
            assertEquals(SettingsEffect.Back, awaitItem())
        }
        assertTrue(!store.state.value.batteryRowShown)
    }

    @Test
    fun opensAiSettingsAndReflectsStatus() = runStoreTest {
        val store = store().apply { attach(backgroundScope) }
        assertEquals(false, store.state.value.aiConfigured)
        ai.saveApiKey("AIzaTest123456")
        ai.setEnabled(true)
        assertEquals(true, store.state.value.aiConfigured)
        assertEquals(true, store.state.value.aiEnabled)

        store.effects.test {
            store.onIntent(SettingsIntent.OpenAiSettings)
            assertEquals(SettingsEffect.OpenAiSettings, awaitItem())
        }
    }
}
