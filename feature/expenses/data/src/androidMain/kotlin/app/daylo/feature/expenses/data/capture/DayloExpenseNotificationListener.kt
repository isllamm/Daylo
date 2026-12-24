package app.daylo.feature.expenses.data.capture

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.daylo.core.common.AppClock
import app.daylo.core.common.AppDispatchers
import app.daylo.core.common.today
import app.daylo.feature.expenses.domain.repository.BudgetRepository
import app.daylo.feature.expenses.domain.repository.CapturedTransactionRepository
import app.daylo.feature.expenses.domain.repository.NotificationListenerAccess
import app.daylo.feature.expenses.domain.rules.BankNotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * 100% offline Android NotificationListenerService that captures Egyptian bank, card, InstaPay,
 * and mobile-wallet expense alerts locally without `READ_SMS` or cloud calls.
 */
class DayloExpenseNotificationListener : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob())

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == applicationContext.packageName) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val text = bigText.ifBlank { extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty() }
        if (title.isBlank() && text.isBlank()) return

        val postedAt = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val parsed = BankNotificationParser.parse(pkg, title, text, postedAt) ?: return

        val koin = GlobalContext.getOrNull() ?: return
        val dispatchers = koin.getOrNull<AppDispatchers>() ?: return
        serviceScope.launch(dispatchers.io) {
            runCatching {
                val budgetRepo = koin.get<BudgetRepository>()
                if (!budgetRepo.settings.first().autoCaptureEnabled) return@launch
                val clock = koin.get<AppClock>()
                val capturedRepo = koin.get<CapturedTransactionRepository>()
                capturedRepo.enqueue(parsed, clock.today())
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

class AndroidNotificationListenerAccess(private val context: Context) : NotificationListenerAccess {
    override val isSupported: Boolean = true

    override fun isEnabled(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        val expected = ComponentName(context, DayloExpenseNotificationListener::class.java).flattenToString()
        val shortName = ComponentName(context, DayloExpenseNotificationListener::class.java).flattenToShortString()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) || it.equals(shortName, ignoreCase = true) }
    }

    override fun openSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
