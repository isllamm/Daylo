package app.daylo.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.resources.Res
import app.daylo.core.designsystem.resources.ds_next_month
import app.daylo.core.designsystem.resources.ds_previous_month
import app.daylo.core.designsystem.resources.ds_today
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloShapes
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minusMonth
import kotlinx.datetime.onDay
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth
import org.jetbrains.compose.resources.stringResource

/**
 * How components write dates in the app's language.
 * The app shell provides the real one; the default writes plain English (tests, previews).
 */
interface DayloDateTexts {
    /** "December 2026". */
    fun monthYear(month: YearMonth): String

    /** "10 December". */
    fun dayMonth(date: LocalDate): String

    /** "Thursday, 10 December", for screen readers and date fields. */
    fun fullDate(date: LocalDate): String

    /** "S" for Sunday. */
    fun weekdayNarrow(date: LocalDate): String
}

private object PlainDayloDates : DayloDateTexts {
    override fun monthYear(month: YearMonth) = "${month.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${month.year}"
    override fun dayMonth(date: LocalDate) = "${date.day} ${date.month.name.lowercase().replaceFirstChar { it.uppercase() }}"
    override fun fullDate(date: LocalDate) = "${date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}, ${dayMonth(date)}"
    override fun weekdayNarrow(date: LocalDate) = date.dayOfWeek.name.take(1)
}

val LocalDayloDates = staticCompositionLocalOf<DayloDateTexts> { PlainDayloDates }

/**
 * A month calendar. Arrows move between months; tap a day to pick it.
 * Weeks start on [firstDayOfWeek]. [today] gets a ring. Days outside [min]..[max] can't be picked.
 */
@Composable
fun DayloDatePicker(
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    firstDayOfWeek: DayOfWeek,
    modifier: Modifier = Modifier,
    today: LocalDate? = null,
    min: LocalDate? = null,
    max: LocalDate? = null,
    color: Color = DayloPalette.Ink,
) {
    val dates = LocalDayloDates.current
    val numbers = LocalDayloNumbers.current
    var month by remember { mutableStateOf(selected.yearMonth) }
    // A new date from outside (for example "Today" was set) shows its month.
    LaunchedEffect(selected) { month = selected.yearMonth }

    val canGoBack = min == null || month.minusMonth().lastDay >= min
    val canGoOn = max == null || month.plusMonth().firstDay <= max
    Column(
        modifier
            .fillMaxWidth()
            .clip(DayloShapes.input)
            .background(Daylo.colors.surfaceAlt)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            DayloIconButton(
                icon = DayloIcons.ChevronBack,
                contentDescription = stringResource(Res.string.ds_previous_month),
                onClick = { if (canGoBack) month = month.minusMonth() },
            )
            DayloText(
                dates.monthYear(month),
                style = Daylo.type.heading,
                modifier = Modifier.weight(1f).semantics { heading() },
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
            )
            DayloIconButton(
                icon = DayloIcons.Chevron,
                contentDescription = stringResource(Res.string.ds_next_month),
                onClick = { if (canGoOn) month = month.plusMonth() },
            )
        }

        val week = (0 until 7).map { firstDayOfWeek.plusDays(it) }
        // Any week works for the letters; this one starts on a Sunday (4 January 2026).
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            week.forEach { day ->
                DayloText(
                    dates.weekdayNarrow(LocalDate(2026, 1, 4 + (day.isoDayNumber % 7))),
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val blanks = (month.firstDay.dayOfWeek.isoDayNumber - firstDayOfWeek.isoDayNumber + 7) % 7
        val cells = blanks + month.numberOfDays
        val rows = (cells + 6) / 7
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until 7) {
                    val day = row * 7 + column - blanks + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..month.numberOfDays) {
                            val date = month.onDay(day)
                            val enabled = (min == null || date >= min) && (max == null || date <= max)
                            DayCell(
                                text = numbers(day.toLong()),
                                description = dates.fullDate(date),
                                isSelected = date == selected,
                                isToday = date == today,
                                enabled = enabled,
                                color = color,
                                onClick = { onSelect(date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    text: String,
    description: String,
    isSelected: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    color: Color,
    onClick: () -> Unit,
) {
    val textColor = when {
        isSelected -> if (color == DayloPalette.Ink) DayloPalette.White else DayloPalette.Ink
        !enabled -> Daylo.colors.textMuted.copy(alpha = 0.4f)
        else -> Daylo.colors.text
    }
    var cell = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .clip(CircleShape)
    if (isSelected) cell = cell.background(color)
    if (isToday && !isSelected) cell = cell.border(1.5.dp, Daylo.colors.text, CircleShape)
    Box(
        cell
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        DayloText(text, style = if (isSelected) Daylo.type.heading else Daylo.type.body, color = textColor, maxLines = 1)
    }
}

private fun DayOfWeek.plusDays(days: Int): DayOfWeek = DayOfWeek((isoDayNumber - 1 + days) % 7 + 1)

/** A row that shows a date and opens the calendar under itself when tapped. */
@Composable
fun DayloDateField(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    firstDayOfWeek: DayOfWeek,
    modifier: Modifier = Modifier,
    label: String? = null,
    today: LocalDate? = null,
    min: LocalDate? = null,
    max: LocalDate? = null,
    color: Color = DayloPalette.Ink,
    trailing: (@Composable () -> Unit)? = null,
) {
    val dates = LocalDayloDates.current
    val todayText = stringResource(Res.string.ds_today)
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
            DayloIcon(DayloIcons.Today, contentDescription = null, tint = Daylo.colors.textMuted, size = 20.dp)
            Column(Modifier.weight(1f)) {
                if (label != null) DayloText(label, style = Daylo.type.caption, color = Daylo.colors.textMuted)
                val text = dates.fullDate(date)
                DayloText(if (date == today) "$todayText · $text" else text, style = Daylo.type.heading, maxLines = 1)
            }
            trailing?.invoke()
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            DayloDatePicker(
                selected = date,
                onSelect = {
                    onDateChange(it)
                    onExpandedChange(false)
                },
                firstDayOfWeek = firstDayOfWeek,
                today = today,
                min = min,
                max = max,
                color = color,
            )
        }
    }
}
