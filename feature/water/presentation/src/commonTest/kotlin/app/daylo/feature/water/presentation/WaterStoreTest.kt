package app.daylo.feature.water.presentation

import app.daylo.core.testing.FakeNotificationAccess
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.water.domain.model.WaterEntry
import app.daylo.feature.water.domain.model.WaterSettings
import app.daylo.feature.water.domain.repository.WaterNotificationGateway
import app.daylo.feature.water.domain.repository.WaterRepository
import app.daylo.feature.water.domain.usecase.AddWaterUseCase
import app.daylo.feature.water.domain.usecase.CheckWaterNotificationsUseCase
import app.daylo.feature.water.domain.usecase.DeleteWaterEntryUseCase
import app.daylo.feature.water.domain.usecase.ObserveWaterEntriesUseCase
import app.daylo.feature.water.domain.usecase.ObserveWaterSettingsUseCase
import app.daylo.feature.water.domain.usecase.RequestWaterNotificationsUseCase
import app.daylo.feature.water.domain.usecase.UpdateWaterSettingsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class WaterStoreTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))
    private val repository = FakeWaterRepository()

    private fun createWaterStore() = WaterStore(
        observeEntries = ObserveWaterEntriesUseCase(repository),
        observeSettings = ObserveWaterSettingsUseCase(repository),
        addWater = AddWaterUseCase(repository, clock),
        deleteEntry = DeleteWaterEntryUseCase(repository),
        clock = clock,
    )

    private fun createSettingsStore(notifications: FakeNotificationAccess = FakeNotificationAccess()): WaterSettingsStore {
        val gateway = object : WaterNotificationGateway {
            override suspend fun isAllowed(): Boolean = notifications.isAllowed()
            override suspend fun request(openSettingsIfBlocked: Boolean): Boolean = notifications.request(openSettingsIfBlocked)
        }
        return WaterSettingsStore(
            observeSettings = ObserveWaterSettingsUseCase(repository),
            updateSettings = UpdateWaterSettingsUseCase(repository),
            checkNotifications = CheckWaterNotificationsUseCase(gateway),
            requestNotifications = RequestWaterNotificationsUseCase(gateway),
        )
    }

    @Test
    fun addingAndRemovingChangesTodaysTotal() = runStoreTest {
        val yesterday = TestAppClock(LocalDateTime(2026, 12, 9, 22, 0)).instant
        repository.add(500, yesterday)
        val store = createWaterStore().apply { attach(backgroundScope) }
        assertEquals(0, store.state.value.totalMl)

        store.onIntent(WaterIntent.Add(250))
        store.onIntent(WaterIntent.Add(500))
        assertEquals(750, store.state.value.totalMl)
        assertEquals(0.3f, store.state.value.progress)

        store.onIntent(WaterIntent.Remove(store.state.value.entries.first().id))
        assertEquals(1, store.state.value.entries.size)
    }

    @Test
    fun aNewDayStartsEmpty() = runStoreTest {
        val store = createWaterStore().apply { attach(backgroundScope) }
        store.onIntent(WaterIntent.Add(250))
        clock.instant = TestAppClock(LocalDateTime(2026, 12, 11, 7, 0)).instant
        store.onIntent(WaterIntent.Refresh)
        assertEquals(0, store.state.value.totalMl)
    }

    @Test
    fun theReminderWindowStaysInOrder() = runStoreTest {
        val store = createSettingsStore().apply { attach(backgroundScope) }
        store.onIntent(WaterSettingsIntent.From(LocalTime(23, 0)))
        assertEquals(LocalTime(23, 0), store.state.value.settings.until)
        store.onIntent(WaterSettingsIntent.Until(LocalTime(6, 0)))
        assertEquals(LocalTime(6, 0), store.state.value.settings.from)
    }

    @Test
    fun turningRemindersOnAsksForNotifications() = runStoreTest {
        val notifications = FakeNotificationAccess(allowed = false, allowOnRequest = false)
        val store = createSettingsStore(notifications).apply { attach(backgroundScope) }
        store.onIntent(WaterSettingsIntent.Reminders(true))
        assertTrue(store.state.value.settings.remindersOn)
        assertTrue(store.state.value.notificationsBlocked)
        assertEquals(1, notifications.requests)
    }

    @Test
    fun theGoalStaysInRange() = runStoreTest {
        val store = createSettingsStore().apply { attach(backgroundScope) }
        store.onIntent(WaterSettingsIntent.Goal(100))
        assertEquals(WaterSettings.GOAL_RANGE.first, store.state.value.settings.goalMl)
    }

    private class FakeWaterRepository : WaterRepository {
        private val entries = MutableStateFlow<List<WaterEntry>>(emptyList())
        private val settingsFlow = MutableStateFlow(WaterSettings())
        private var nextId = 1L

        override fun observeEntries(from: Instant, to: Instant): Flow<List<WaterEntry>> =
            entries.map { list -> list.filter { it.at >= from && it.at < to }.sortedByDescending { it.at } }

        override suspend fun total(from: Instant, to: Instant) = entries.value.filter { it.at >= from && it.at < to }.sumOf { it.amountMl }

        override suspend fun add(amountMl: Int, at: Instant): Long {
            val id = nextId++
            entries.update { it + WaterEntry(id, amountMl, at) }
            return id
        }

        override suspend fun delete(id: Long) = entries.update { list -> list.filter { it.id != id } }

        override val settings: Flow<WaterSettings> = settingsFlow
        override suspend fun updateSettings(change: (WaterSettings) -> WaterSettings) = settingsFlow.update(change)
    }
}
