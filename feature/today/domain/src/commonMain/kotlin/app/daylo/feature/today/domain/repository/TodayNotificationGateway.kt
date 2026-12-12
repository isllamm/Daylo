package app.daylo.feature.today.domain.repository

interface TodayNotificationGateway {
    suspend fun isAllowed(): Boolean
    suspend fun request(openSettingsIfBlocked: Boolean): Boolean
}
