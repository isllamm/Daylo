package app.daylo.feature.settings

import app.daylo.core.backup.BackupSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Instant

class FakeBackupSettings(last: Instant? = null, monthly: Boolean = true) : BackupSettings {
    override val lastBackupAt = MutableStateFlow(last)
    override val monthlyReminder = MutableStateFlow(monthly)

    override suspend fun setLastBackupAt(at: Instant) {
        lastBackupAt.value = at
    }

    override suspend fun setMonthlyReminder(on: Boolean) {
        monthlyReminder.value = on
    }
}
