package app.daylo.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import kotlinx.coroutines.delay

@Stable
class DayloToastState {
    var message: String? by mutableStateOf(null)
        private set
    internal var showCount by mutableIntStateOf(0)
        private set

    fun show(text: String) {
        message = text
        showCount++
    }

    internal fun hide() {
        message = null
    }
}

@Composable
fun rememberDayloToastState(): DayloToastState = remember { DayloToastState() }

/** The app's one toast. The app shell provides it and draws the host; screens call `LocalDayloToast.current.show(...)`. */
val LocalDayloToast = staticCompositionLocalOf { DayloToastState() }

/** Shows the state's message for about two seconds. Screen readers read it out. */
@Composable
fun DayloToastHost(state: DayloToastState, modifier: Modifier = Modifier) {
    LaunchedEffect(state.showCount) {
        if (state.message != null) {
            delay(2200)
            state.hide()
        }
    }
    // Keep the last text on screen while the toast slides away.
    val last = remember { arrayOf("") }
    state.message?.let { last[0] = it }
    AnimatedVisibility(
        visible = state.message != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        Box(
            Modifier
                .shadow(12.dp, DayloShapes.pill, clip = false)
                .clip(DayloShapes.pill)
                .background(Daylo.colors.button)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            DayloText(last[0], style = Daylo.type.label, color = Daylo.colors.onButton)
        }
    }
}
