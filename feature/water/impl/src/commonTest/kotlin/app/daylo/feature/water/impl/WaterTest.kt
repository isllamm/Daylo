package app.daylo.feature.water.impl

import app.daylo.core.testing.FakeNotificationAccess
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runViewModelTest
import app.daylo.feature.water.impl.domain.WaterEntry
import app.daylo.feature.water.impl.domain.WaterRepository
import app.daylo.feature.water.impl.domain.WaterSettings
import app.daylo.feature.water.impl.presentation.WaterIntent
import app.daylo.feature.water.impl.presentation.WaterSettingsIntent
import app.daylo.feature.water.impl.presentation.WaterSettingsViewModel
import app.daylo.feature.water.impl.presentation.WaterViewModel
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

class WaterTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))
    private val repository = FakeWaterRepository()

    @Test
    fun addingAndRemovingChangesTodaysTotal() = runViewModelTest {
        val yesterday = TestAppClock(LocalDateTime(2026, 12, 9, 22, 0)).instant
        repository.add(500, yesterday)
        val viewModel = WaterViewModel(repository, clock)
        assertEquals(0, viewModel.state.value.totalMl)

        viewModel.onIntent(WaterIntent.Add(250))
        viewModel.onIntent(WaterIntent.Add(500))
        assertEquals(750, viewModel.state.value.totalMl)
        assertEquals(0.3f, viewModel.state.value.progress)

        viewModel.onIntent(WaterIntent.Remove(viewModel.state.value.entries.first().id))
        assertEquals(1, viewModel.state.value.entries.size)
    }

    @Test
    fun aNewDayStartsEmpty() = runViewModelTest {
        val viewModel = WaterViewModel(repository, clock)
        viewModel.onIntent(WaterIntent.Add(250))
        clock.instant = TestAppClock(LocalDateTime(2026, 12, 11, 7, 0)).instant
        viewModel.onIntent(WaterIntent.Refresh)
        assertEquals(0, viewModel.state.value.totalMl)
    }

    @Test
    fun theReminderWindowStaysInOrder() = runViewModelTest {
        val viewModel = WaterSettingsViewModel(repository, FakeNotificationAccess())
        viewModel.onIntent(WaterSettingsIntent.From(LocalTime(23, 0)))
        assertEquals(LocalTime(23, 0), viewModel.state.value.settings.until)
        viewModel.onIntent(WaterSettingsIntent.Until(LocalTime(6, 0)))
        assertEquals(LocalTime(6, 0), viewModel.state.value.settings.from)
    }

    @Test
    fun turningRemindersOnAsksForNotifications() = runViewModelTest {
        val notifications = FakeNotificationAccess(allowed = false, allowOnRequest = false)
        val viewModel = WaterSettingsViewModel(repository, notifications)
        viewModel.onIntent(WaterSettingsIntent.Reminders(true))
        assertTrue(viewModel.state.value.settings.remindersOn)
        assertTrue(viewModel.state.value.notificationsBlocked)
        assertEquals(1, notifications.requests)
    }

    @Test
    fun theGoalStaysInRange() = runViewModelTest {
        val viewModel = WaterSettingsViewModel(repository, FakeNotificationAccess())
        viewModel.onIntent(WaterSettingsIntent.Goal(100))
        assertEquals(WaterSettings.GOAL_RANGE.first, viewModel.state.value.settings.goalMl)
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
