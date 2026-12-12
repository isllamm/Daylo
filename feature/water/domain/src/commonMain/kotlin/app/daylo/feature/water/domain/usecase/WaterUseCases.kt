package app.daylo.feature.water.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.feature.water.domain.model.WaterEntry
import app.daylo.feature.water.domain.model.WaterSettings
import app.daylo.feature.water.domain.repository.WaterNotificationGateway
import app.daylo.feature.water.domain.repository.WaterRepository
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalTime

class ObserveWaterEntriesUseCase(private val repository: WaterRepository) {
    operator fun invoke(from: Instant, to: Instant): Flow<List<WaterEntry>> = repository.observeEntries(from, to)
}

class ObserveWaterSettingsUseCase(private val repository: WaterRepository) {
    operator fun invoke(): Flow<WaterSettings> = repository.settings
}

class AddWaterUseCase(
    private val repository: WaterRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(amountMl: Int): Long = repository.add(amountMl, clock.now())
}

class DeleteWaterEntryUseCase(private val repository: WaterRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

class UpdateWaterSettingsUseCase(private val repository: WaterRepository) {
    suspend fun setGoal(goalMl: Int) = repository.updateSettings {
        it.copy(goalMl = goalMl.coerceIn(WaterSettings.GOAL_RANGE))
    }

    suspend fun setReminders(on: Boolean) = repository.updateSettings {
        it.copy(remindersOn = on)
    }

    suspend fun setInterval(minutes: Int) = repository.updateSettings {
        it.copy(everyMinutes = minutes)
    }

    /** "Until" never comes before "From": the other end moves along. */
    suspend fun setFromTime(time: LocalTime) = repository.updateSettings {
        it.copy(from = time, until = maxOf(it.until, time))
    }

    suspend fun setUntilTime(time: LocalTime) = repository.updateSettings {
        it.copy(until = time, from = minOf(it.from, time))
    }
}

class CheckWaterNotificationsUseCase(private val gateway: WaterNotificationGateway) {
    suspend operator fun invoke(): Boolean = gateway.isAllowed()
}

class RequestWaterNotificationsUseCase(private val gateway: WaterNotificationGateway) {
    suspend operator fun invoke(openSettingsIfBlocked: Boolean): Boolean = gateway.request(openSettingsIfBlocked)
}
