package app.daylo.core.lock

import app.daylo.core.lock.resources.Res
import app.daylo.core.lock.resources.lock_prompt_subtitle
import app.daylo.core.ui.AppText
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication

/** Face ID or Touch ID, falling back to the passcode (the "device owner" policy). */
@OptIn(ExperimentalForeignApi::class)
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class IosDeviceLock(private val text: AppText) : DeviceLock {
    override suspend fun support(): LockSupport =
        if (LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, error = null)) LockSupport.Ready else LockSupport.NoScreenLock

    override suspend fun confirm(): Boolean {
        val context = LAContext()
        if (!context.canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, error = null)) return false
        val reason = text.get(Res.string.lock_prompt_subtitle)
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { context.invalidate() }
            context.evaluatePolicy(LAPolicyDeviceOwnerAuthentication, localizedReason = reason) { success, _ ->
                if (continuation.isActive) continuation.resume(success)
            }
        }
    }

    // The Swift side covers the screen in the app switcher while this is on (ContentView.swift).
    override fun hidePreviews(hide: Boolean) {
        IosLockPreviews.hidden = hide
    }
}

/** Read by Swift through DayloIos.hidesPreviews(). */
object IosLockPreviews {
    var hidden: Boolean = false
        internal set
}
