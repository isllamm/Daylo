package app.daylo.feature.medicine.data.repository

import app.daylo.core.reminders.NotificationAccess
import app.daylo.feature.medicine.domain.repository.MedicineNotificationGateway

class MedicineNotificationGatewayImpl(
    private val notifications: NotificationAccess,
) : MedicineNotificationGateway {
    override suspend fun isAllowed(): Boolean = notifications.isAllowed()
    override suspend fun request(openSettingsIfBlocked: Boolean): Boolean = notifications.request(openSettingsIfBlocked)
}
