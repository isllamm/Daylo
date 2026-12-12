package app.daylo.core.lock.android

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import app.daylo.core.lock.DeviceLock
import app.daylo.core.lock.LockSupport
import app.daylo.core.lock.resources.Res
import app.daylo.core.lock.resources.lock_prompt_subtitle
import app.daylo.core.lock.resources.lock_prompt_title
import app.daylo.core.ui.AppText
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.lang.ref.WeakReference
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** The prompt opens over the current screen. Call [attach] in onCreate and [detach] in onDestroy. */
object DeviceLockBridge {
    private var activity: WeakReference<ComponentActivity>? = null
    private var hidePreviews = false

    fun attach(activity: ComponentActivity) {
        this.activity = WeakReference(activity)
        apply(activity)
    }

    fun detach(activity: ComponentActivity) {
        if (this.activity?.get() === activity) this.activity = null
    }

    internal fun current(): ComponentActivity? = activity?.get()

    internal fun setHidePreviews(hide: Boolean) {
        hidePreviews = hide
        current()?.let { activity -> activity.runOnUiThread { apply(activity) } }
    }

    private fun apply(activity: ComponentActivity) {
        // Android 13 and newer can leave Daylo's screen out of the recent apps list.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) activity.setRecentsScreenshotEnabled(!hidePreviews)
    }
}

/**
 * Uses Android's own BiometricPrompt, which also offers the PIN, pattern or password.
 * Android 10 and newer: older versions can't mix the fingerprint and the screen lock in one prompt.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AndroidDeviceLock(private val context: Context, private val text: AppText) : DeviceLock {

    override suspend fun support(): LockSupport {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return LockSupport.NotSupported
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        return if (keyguard?.isDeviceSecure == true) LockSupport.Ready else LockSupport.NoScreenLock
    }

    override suspend fun confirm(): Boolean {
        if (support() != LockSupport.Ready) return false
        val activity = DeviceLockBridge.current() ?: return false
        val title = text.get(Res.string.lock_prompt_title)
        val subtitle = text.get(Res.string.lock_prompt_subtitle)
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                val cancel = CancellationSignal()
                continuation.invokeOnCancellation { cancel.cancel() }
                val builder = BiometricPrompt.Builder(activity).setTitle(title).setSubtitle(subtitle)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                } else {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }
                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        if (continuation.isActive) continuation.resume(true)
                    }

                    // Cancelled, too many tries, or no screen lock. A finger that isn't recognised
                    // calls onAuthenticationFailed instead, and the prompt stays open for another try.
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        if (continuation.isActive) continuation.resume(false)
                    }
                }
                builder.build().authenticate(cancel, activity.mainExecutor, callback)
            }
        }
    }

    override fun hidePreviews(hide: Boolean) = DeviceLockBridge.setHidePreviews(hide)
}
