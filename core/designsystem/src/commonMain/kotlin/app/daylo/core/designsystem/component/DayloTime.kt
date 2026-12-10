package app.daylo.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.resources.Res
import app.daylo.core.designsystem.resources.ds_am
import app.daylo.core.designsystem.resources.ds_decrease
import app.daylo.core.designsystem.resources.ds_hour
import app.daylo.core.designsystem.resources.ds_increase
import app.daylo.core.designsystem.resources.ds_minute
import app.daylo.core.designsystem.resources.ds_period
import app.daylo.core.designsystem.resources.ds_pm
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import kotlin.math.abs
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** "8:05 AM" or "٨:٠٥ ص", written the same way as the picker shows it. */
@Composable
fun dayloTimeText(hour: Int, minute: Int): String {
    val numbers = LocalDayloNumbers.current
    val hour12 = (hour % 12).let { if (it == 0) 12 else it }
    val period = stringResource(if (hour < 12) Res.string.ds_am else Res.string.ds_pm)
    return numbers(hour12.toLong()) + ":" + numbers.twoDigits(minute) + " " + period
}

/**
 * A time picker with three wheels: hour, minute (in [minuteStep] steps) and AM/PM.
 * Scroll a wheel or tap a number. Screen readers get one adjustable item per wheel.
 */
@Composable
fun DayloTimePicker(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
    minuteStep: Int = 5,
) {
    val numbers = LocalDayloNumbers.current
    val change by rememberUpdatedState(onTimeChange)
    val hour12Index = (hour % 12).let { if (it == 0) 11 else it - 1 } // 1..12 as 0..11
    val isPm = hour >= 12
    val minuteCount = 60 / minuteStep
    val minuteIndex = (minute / minuteStep).coerceIn(0, minuteCount - 1)

    fun hour24(index12: Int, pm: Boolean): Int {
        val h = (index12 + 1) % 12
        return if (pm) h + 12 else h
    }

    val am = stringResource(Res.string.ds_am)
    val pm = stringResource(Res.string.ds_pm)
    Row(
        modifier
            .fillMaxWidth()
            .clip(DayloShapes.input)
            .background(Daylo.colors.surfaceAlt)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Wheel(
            count = 12,
            selected = hour12Index,
            onSelect = { change(hour24(it, isPm), minute) },
            label = { numbers((it + 1).toLong()) },
            name = stringResource(Res.string.ds_hour),
            modifier = Modifier.weight(1f),
        )
        Wheel(
            count = minuteCount,
            selected = minuteIndex,
            onSelect = { change(hour, it * minuteStep) },
            label = { numbers.twoDigits(it * minuteStep) },
            name = stringResource(Res.string.ds_minute),
            modifier = Modifier.weight(1f),
        )
        Wheel(
            count = 2,
            selected = if (isPm) 1 else 0,
            onSelect = { change(hour24(hour12Index, pm = it == 1), minute) },
            label = { if (it == 1) pm else am },
            name = stringResource(Res.string.ds_period),
            modifier = Modifier.weight(1f),
        )
    }
}

private val WheelItemHeight = 44.dp
private const val WHEEL_VISIBLE_ITEMS = 5

@Composable
private fun Wheel(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    label: (Int) -> String,
    name: String,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val scope = rememberCoroutineScope()
    val select by rememberUpdatedState(onSelect)

    // The item closest to the middle of the wheel.
    val centered by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2f
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2f - middle) }?.index ?: state.firstVisibleItemIndex
        }
    }
    // When a scroll ends, the middle item is the new value.
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.drop(1).filter { !it }.collect {
            if (centered != selected) select(centered.coerceIn(0, count - 1))
        }
    }
    // The value changed from outside (for example AM/PM moved the hour): follow it.
    LaunchedEffect(selected) {
        if (!state.isScrollInProgress && centered != selected) state.animateScrollToItem(selected)
    }

    val increase = stringResource(Res.string.ds_increase)
    val decrease = stringResource(Res.string.ds_decrease)
    Box(
        modifier
            .height(WheelItemHeight * WHEEL_VISIBLE_ITEMS)
            .clearAndSetSemantics {
                contentDescription = name
                stateDescription = label(selected)
                role = Role.DropdownList
                customActions = listOf(
                    CustomAccessibilityAction(increase) {
                        if (selected < count - 1) select(selected + 1)
                        true
                    },
                    CustomAccessibilityAction(decrease) {
                        if (selected > 0) select(selected - 1)
                        true
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(WheelItemHeight)
                .clip(DayloShapes.square)
                .background(Daylo.colors.surface),
        )
        LazyColumn(
            state = state,
            flingBehavior = fling,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = WheelItemHeight * (WHEEL_VISIBLE_ITEMS / 2)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(count) { index ->
                val isCentered = index == centered
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(WheelItemHeight)
                        .clickable { scope.launch { state.animateScrollToItem(index) } },
                    contentAlignment = Alignment.Center,
                ) {
                    DayloText(
                        label(index),
                        style = if (isCentered) Daylo.type.heading else Daylo.type.body,
                        color = if (isCentered) Daylo.colors.text else Daylo.colors.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * A row that shows a time and opens the picker under itself when tapped.
 * [trailing] can hold a remove button.
 */
@Composable
fun DayloTimeField(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(DayloShapes.input)
                .background(Daylo.colors.surfaceAlt)
                .clickable(role = Role.Button, onClickLabel = label) { onExpandedChange(!expanded) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayloIcon(DayloIcons.Clock, contentDescription = null, tint = Daylo.colors.textMuted, size = 20.dp)
            Column(Modifier.weight(1f)) {
                if (label != null) DayloText(label, style = Daylo.type.caption, color = Daylo.colors.textMuted)
                DayloText(dayloTimeText(hour, minute), style = Daylo.type.heading)
            }
            trailing?.invoke()
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            DayloTimePicker(hour, minute, onTimeChange)
        }
    }
}
