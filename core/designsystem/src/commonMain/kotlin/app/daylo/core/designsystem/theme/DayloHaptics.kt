package app.daylo.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** Subtle cross-platform haptic pulses for tabs, quick-add, and completions. */
@Stable
class DayloHaptics internal constructor(private val feedback: HapticFeedback) {
    /** Light tick for tab switches and counters. */
    fun tick() = feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)

    /** Slightly firmer pulse for confirmations and completions. */
    fun confirm() = feedback.performHapticFeedback(HapticFeedbackType.LongPress)
}

@Composable
fun rememberDayloHaptics(): DayloHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { DayloHaptics(feedback) }
}
