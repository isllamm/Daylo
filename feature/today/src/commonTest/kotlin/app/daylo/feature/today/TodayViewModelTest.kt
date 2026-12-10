package app.daylo.feature.today

import app.cash.turbine.test
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runViewModelTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class TodayViewModelTest {
    @Test
    fun showsTheDateAndAMorningGreeting() = runViewModelTest {
        val viewModel = TodayViewModel(TestAppClock(LocalDateTime(2026, 12, 10, 8, 30)))
        assertEquals(TodayState(Greeting.Morning, LocalDate(2026, 12, 10)), viewModel.state.value)
    }

    @Test
    fun refreshPicksUpTheNewTime() = runViewModelTest {
        val clock = TestAppClock(LocalDateTime(2026, 12, 10, 8, 0))
        val viewModel = TodayViewModel(clock)
        clock.instant = TestAppClock(LocalDateTime(2026, 12, 11, 23, 0)).instant
        viewModel.onIntent(TodayIntent.Refresh)
        assertEquals(TodayState(Greeting.Night, LocalDate(2026, 12, 11)), viewModel.state.value)
    }

    @Test
    fun settingsButtonSendsANavigationEffect() = runViewModelTest {
        val viewModel = TodayViewModel(TestAppClock(LocalDateTime(2026, 12, 10, 8, 0)))
        viewModel.effects.test {
            viewModel.onIntent(TodayIntent.OpenSettings)
            assertEquals(TodayEffect.OpenSettings, awaitItem())
        }
    }

    @Test
    fun greetingFollowsTheHour() {
        assertEquals(Greeting.Night, Greeting.forHour(4))
        assertEquals(Greeting.Morning, Greeting.forHour(5))
        assertEquals(Greeting.Afternoon, Greeting.forHour(12))
        assertEquals(Greeting.Evening, Greeting.forHour(17))
        assertEquals(Greeting.Night, Greeting.forHour(22))
    }
}
