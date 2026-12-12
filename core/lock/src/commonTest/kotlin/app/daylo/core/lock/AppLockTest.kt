package app.daylo.core.lock

import app.daylo.core.testing.TestAppClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration.Companion.seconds

class AppLockTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))
    private val settings = MemoryLockSettings()
    private val device = FakeDeviceLock()
    private val lock = AppLock(settings, device, clock)

    @Test
    fun withTheLockOffDayloJustOpens() = runTest {
        lock.onForeground()
        assertEquals(LockState.Open, lock.state.value)
    }

    @Test
    fun startsLockedAndOpensOnlyForYou() = runTest {
        settings.on.value = true
        lock.onForeground()
        assertEquals(LockState.Locked, lock.state.value)

        device.answer = false
        lock.unlock()
        assertEquals(LockState.Locked, lock.state.value)

        device.answer = true
        lock.unlock()
        assertEquals(LockState.Open, lock.state.value)
    }

    @Test
    fun aShortTripAwayDoesNotLockAgain() = runTest {
        settings.on.value = true
        lock.onForeground()
        lock.unlock()

        lock.onBackground()
        clock.instant += 20.seconds
        lock.onForeground()
        assertEquals(LockState.Open, lock.state.value)

        lock.onBackground()
        clock.instant += AppLock.AWAY_GRACE + 1.seconds
        lock.onForeground()
        assertEquals(LockState.Locked, lock.state.value)
    }

    @Test
    fun thePromptItselfIsNotATripAway() = runTest {
        settings.on.value = true
        lock.onForeground()
        // Typing the PIN opens a system screen over Daylo for a while.
        device.whileAsking = {
            lock.onBackground()
            clock.instant += 90.seconds
        }
        lock.unlock()
        lock.onForeground()
        assertEquals(LockState.Open, lock.state.value)
    }

    @Test
    fun theLockScreenAsksByItselfOnlyOnce() = runTest {
        settings.on.value = true
        lock.onForeground()
        device.answer = false
        lock.unlockOnShow()
        lock.unlockOnShow()
        assertEquals(1, device.asked, "after a cancel, only the Unlock button asks again")
        lock.unlock()
        assertEquals(2, device.asked)

        // The next time it locks, it asks by itself again.
        device.answer = true
        lock.unlock()
        lock.onBackground()
        clock.instant += AppLock.AWAY_GRACE + 1.seconds
        lock.onForeground()
        lock.unlockOnShow()
        assertEquals(4, device.asked)
        assertEquals(LockState.Open, lock.state.value)
    }

    @Test
    fun turningOnNeedsAScreenLockAndAsksOnce() = runTest {
        device.support = LockSupport.NoScreenLock
        assertEquals(LockSupport.NoScreenLock, lock.turnOn(true))
        assertFalse(settings.on.value)

        device.support = LockSupport.Ready
        device.answer = false
        lock.turnOn(true)
        assertFalse(settings.on.value, "a cancelled prompt leaves it off")

        device.answer = true
        lock.turnOn(true)
        assertTrue(settings.on.value)
        assertTrue(device.hidden)

        lock.turnOn(false)
        assertFalse(settings.on.value)
        assertFalse(device.hidden)
    }

    private class MemoryLockSettings : AppLockSettings {
        val on = MutableStateFlow(false)
        override val isOn: Flow<Boolean> = on
        override suspend fun setOn(on: Boolean) {
            this.on.value = on
        }
    }

    private class FakeDeviceLock : DeviceLock {
        var support = LockSupport.Ready
        var answer = true
        var hidden = false
        var whileAsking: suspend () -> Unit = {}
        var asked = 0

        override suspend fun support(): LockSupport = support
        override suspend fun confirm(): Boolean {
            asked++
            whileAsking()
            return answer
        }
        override fun hidePreviews(hide: Boolean) {
            hidden = hide
        }
    }
}
