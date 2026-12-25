package app.daylo.shared.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.daylo.core.designsystem.component.DayloAiOrb
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.dayloMeshGradient
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.lock_body
import app.daylo.shared.resources.lock_title
import app.daylo.shared.resources.lock_unlock
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

/**
 * Covers the whole app while it is locked, and takes every touch so nothing underneath can be used.
 * [showUnlock] is false while the setting is still being read, so a phone without the lock
 * never sees a "locked" flash at start.
 */
@Composable
internal fun LockCover(
    showUnlock: Boolean,
    onShow: suspend () -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meshColors = listOf(
        Daylo.colors.background,
        Daylo.colors.iris.copy(alpha = if (Daylo.colors.isDark) 0.34f else 0.18f),
        Daylo.colors.cobalt.copy(alpha = if (Daylo.colors.isDark) 0.28f else 0.14f),
        Daylo.colors.background,
    )
    Box(
        modifier
            .fillMaxSize()
            .dayloMeshGradient(meshColors)
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
        contentAlignment = Alignment.Center,
    ) {
        if (!showUnlock) return@Box
        DayloAiOrb(
            colors = listOf(Daylo.colors.iris, Daylo.colors.cobalt, Daylo.colors.sage),
            modifier = Modifier.size(220.dp),
            active = true,
        )
        DayloEmptyState(
            icon = DayloIcons.Lock,
            color = DayloPalette.Violet,
            title = stringResource(Res.string.lock_title),
            body = stringResource(Res.string.lock_body),
            actionText = stringResource(Res.string.lock_unlock),
            onAction = onUnlock,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        // Ask once by itself, when the app is fully on screen (the prompt needs that on Android).
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(Unit) {
            lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            onShow()
        }
    }
}
