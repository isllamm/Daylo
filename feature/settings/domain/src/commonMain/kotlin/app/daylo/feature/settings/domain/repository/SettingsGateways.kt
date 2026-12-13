package app.daylo.feature.settings.domain.repository

import app.daylo.feature.settings.domain.model.AiModelChoice
import app.daylo.feature.settings.domain.model.AiPrivacyScope
import app.daylo.feature.settings.domain.model.AiSettingsSnapshot
import app.daylo.feature.settings.domain.model.AiTestOutcome
import app.daylo.feature.settings.domain.model.AppLockOutcome
import app.daylo.feature.settings.domain.model.BackupFailureReason
import app.daylo.feature.settings.domain.model.PickedBackupFile
import app.daylo.feature.settings.domain.model.RestoredBackupInfo
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface BackupGateway {
    val lastBackupAt: Flow<Instant?>
    val monthlyReminder: Flow<Boolean>
    suspend fun setLastBackupAt(at: Instant)
    suspend fun setMonthlyReminder(on: Boolean)
    suspend fun export(passphrase: String): ByteArray
    fun inspect(file: ByteArray): BackupFailureReason?
    suspend fun restore(file: ByteArray, passphrase: String): RestoredBackupInfo
    suspend fun saveFile(bytes: ByteArray, suggestedName: String): Boolean
    suspend fun pickFile(): PickedBackupFile?
}

interface AppLockGateway {
    val isOn: Flow<Boolean>
    suspend fun turnOn(on: Boolean): AppLockOutcome
}

interface DevicePermissionsGateway {
    val batterySupported: Boolean
    suspend fun notificationsAllowed(): Boolean
    suspend fun requestNotifications(openSettingsIfBlocked: Boolean): Boolean
    fun openNotificationSettings()
    fun batteryUnrestricted(): Boolean
    fun openBatterySettings()
}

/** Shows one notification now, so the user can see that reminders reach them. */
fun interface TestReminderGateway {
    suspend fun send()
}

interface AiSettingsGateway {
    fun observe(): Flow<AiSettingsSnapshot>
    suspend fun setEnabled(enabled: Boolean)
    suspend fun saveApiKey(rawKey: String)
    suspend fun clearApiKey()
    suspend fun setModel(model: AiModelChoice)
    suspend fun setScopeEnabled(scope: AiPrivacyScope, enabled: Boolean)
    suspend fun testConnection(): AiTestOutcome
}
