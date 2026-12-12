package app.daylo.core.lock

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import app.daylo.core.common.AppClock
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Whether this phone can confirm it's you. */
enum class LockSupport {
    Ready,

    /** The phone has no PIN, pattern or password, so there is nothing to ask for. */
    NoScreenLock,

    /** The phone's system is too old for the prompt Daylo uses (Android 9 and older). */
    NotSupported,
}

/** The phone's own unlock prompt: fingerprint, face, or the screen lock PIN. */
interface DeviceLock {
    suspend fun support(): LockSupport

    /** Shows the prompt. True when the person confirmed it's them. */
    suspend fun confirm(): Boolean

    /** Hides Daylo's screens in the recent apps list while the lock is on (where the phone allows it). */
    fun hidePreviews(hide: Boolean)
}

interface AppLockSettings {
    val isOn: Flow<Boolean>
    suspend fun setOn(on: Boolean)
}

/**
 * Kept on this phone only: the key starts with "device_", so a backup restored
 * on another phone doesn't lock it (or unlock it).
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DataStoreAppLockSettings(private val dataStore: DataStore<Preferences>) : AppLockSettings {
    override val isOn: Flow<Boolean> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { it[ON] ?: false }
        .distinctUntilChanged()

    override suspend fun setOn(on: Boolean) {
        dataStore.edit { it[ON] = on }
    }

    private companion object {
        val ON = booleanPreferencesKey("device_app_lock")
    }
}

enum class LockState {
    /** Reading the setting at start; the screen stays covered. */
    Checking,
    Locked,
    Open,
}

/**
 * Decides when Daylo is locked: when it starts, and when you come back after more than
 * [AWAY_GRACE] away. Short trips (the share sheet, a file or photo picker, the unlock prompt itself)
 * don't lock it again.
 */
@Inject
@SingleIn(AppScope::class)
class AppLock(
    private val settings: AppLockSettings,
    private val device: DeviceLock,
    private val clock: AppClock,
) {
    private val _state = MutableStateFlow(LockState.Checking)
    val state: StateFlow<LockState> = _state.asStateFlow()

    val isOn: Flow<Boolean> get() = settings.isOn

    /** The last saved setting, so coming back can lock at once, before the first frame. */
    private var lastKnownOn = false
    private var leftAt: Instant? = null
    private var prompting = false
    private var promptedForThisLock = false

    /**
     * Call when the app starts or comes back to the screen. Run it undispatched: the part before
     * the first suspension covers the screen right away when the lock is due.
     */
    suspend fun onForeground() {
        val left = leftAt
        leftAt = null
        val away = left != null && clock.now() - left > AWAY_GRACE
        if (lastKnownOn && away) lock()
        val on = settings.isOn.first()
        lastKnownOn = on
        device.hidePreviews(on)
        when {
            !on -> _state.value = LockState.Open
            _state.value == LockState.Checking || away -> lock()
        }
    }

    /** Call when the app leaves the screen. */
    fun onBackground() {
        if (!prompting) leftAt = clock.now()
    }

    /** Asks once by itself when the lock screen shows; after that only the Unlock button asks. */
    suspend fun unlockOnShow() {
        if (promptedForThisLock) return
        promptedForThisLock = true
        unlock()
    }

    /** Shows the phone's prompt; opens Daylo when it was you. */
    suspend fun unlock() {
        if (_state.value != LockState.Locked || prompting) return
        promptedForThisLock = true
        if (ask()) _state.value = LockState.Open
    }

    /**
     * Turns the lock on or off from Settings. Turning it on asks once, so it's known to work
     * and you can't lock yourself out. Returns why it can't be turned on, or [LockSupport.Ready].
     */
    suspend fun turnOn(on: Boolean): LockSupport {
        if (!on) {
            settings.setOn(false)
            lastKnownOn = false
            device.hidePreviews(false)
            return LockSupport.Ready
        }
        val support = device.support()
        if (support != LockSupport.Ready) return support
        if (ask()) {
            settings.setOn(true)
            lastKnownOn = true
            device.hidePreviews(true)
            _state.value = LockState.Open
        }
        return LockSupport.Ready
    }

    private fun lock() {
        if (_state.value != LockState.Locked) promptedForThisLock = false
        _state.value = LockState.Locked
    }

    private suspend fun ask(): Boolean {
        prompting = true
        return try {
            device.confirm()
        } finally {
            prompting = false
            leftAt = null
        }
    }

    companion object {
        val AWAY_GRACE = 30.seconds
    }
}
