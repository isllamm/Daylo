package app.daylo.core.reminders.ios

import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.reminders.NotificationAccess
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatus
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class IosNotificationAccess : NotificationAccess {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun isAllowed(): Boolean = status().isAllowed()

    override suspend fun request(openSettingsIfBlocked: Boolean): Boolean {
        val status = status()
        if (status.isAllowed()) return true
        // iOS asks only once; after "Don't Allow" only Settings can turn notifications on.
        if (status != UNAuthorizationStatusNotDetermined) {
            if (openSettingsIfBlocked) openSettings()
            return false
        }
        return suspendCancellableCoroutine { continuation ->
            center.requestAuthorizationWithOptions(
                UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
            ) { granted, _ -> continuation.resume(granted) }
        }
    }

    override fun openSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
    }

    private suspend fun status(): UNAuthorizationStatus = withContext(Dispatchers.Default) {
        suspendCancellableCoroutine { continuation ->
            center.getNotificationSettingsWithCompletionHandler { settings ->
                continuation.resume(settings?.authorizationStatus ?: UNAuthorizationStatusNotDetermined)
            }
        }
    }

    private fun UNAuthorizationStatus.isAllowed(): Boolean =
        this == UNAuthorizationStatusAuthorized || this == UNAuthorizationStatusProvisional || this == UNAuthorizationStatusEphemeral
}

/** iOS has no per-app battery saving that delays scheduled notifications. */
@Inject
@ContributesBinding(AppScope::class)
class IosBatteryOptimization : BatteryOptimization {
    override val isSupported: Boolean = false
    override fun isIgnored(): Boolean = true
    override fun openSettings() = Unit
}
