package app.daylo.feature.today.data.repository

import app.daylo.core.reminders.NotificationAccess
import app.daylo.feature.today.domain.repository.TodayNotificationGateway

class TodayNotificationGatewayImpl(
    private val notifications: NotificationAccess,
) : TodayNotificationGateway {
    override suspend fun isAllowed(): Boolean = notifications.isAllowed()
    override suspend fun request(openSettingsIfBlocked: Boolean): Boolean = notifications.request(openSettingsIfBlocked)
}
