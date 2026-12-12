package app.daylo.feature.medicine.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.daylo.core.common.AppConfig
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.feature.medicine.domain.model.DoseState
import app.daylo.feature.medicine.presentation.resources.Res
import app.daylo.feature.medicine.presentation.resources.medicine_day_full_fri
import app.daylo.feature.medicine.presentation.resources.medicine_day_full_mon
import app.daylo.feature.medicine.presentation.resources.medicine_day_full_sat
import app.daylo.feature.medicine.presentation.resources.medicine_day_full_sun
import app.daylo.feature.medicine.presentation.resources.medicine_day_full_thu
import app.daylo.feature.medicine.presentation.resources.medicine_day_full_tue
import app.daylo.feature.medicine.presentation.resources.medicine_day_full_wed
import app.daylo.feature.medicine.presentation.resources.medicine_day_narrow_fri
import app.daylo.feature.medicine.presentation.resources.medicine_day_narrow_mon
import app.daylo.feature.medicine.presentation.resources.medicine_day_narrow_sat
import app.daylo.feature.medicine.presentation.resources.medicine_day_narrow_sun
import app.daylo.feature.medicine.presentation.resources.medicine_day_narrow_thu
import app.daylo.feature.medicine.presentation.resources.medicine_day_narrow_tue
import app.daylo.feature.medicine.presentation.resources.medicine_day_narrow_wed
import app.daylo.feature.medicine.presentation.resources.medicine_day_short_fri
import app.daylo.feature.medicine.presentation.resources.medicine_day_short_mon
import app.daylo.feature.medicine.presentation.resources.medicine_day_short_sat
import app.daylo.feature.medicine.presentation.resources.medicine_day_short_sun
import app.daylo.feature.medicine.presentation.resources.medicine_day_short_thu
import app.daylo.feature.medicine.presentation.resources.medicine_day_short_tue
import app.daylo.feature.medicine.presentation.resources.medicine_day_short_wed
import app.daylo.feature.medicine.presentation.resources.medicine_due
import app.daylo.feature.medicine.presentation.resources.medicine_every_day
import app.daylo.feature.medicine.presentation.resources.medicine_missed
import app.daylo.feature.medicine.presentation.resources.medicine_separator
import app.daylo.feature.medicine.presentation.resources.medicine_skipped
import app.daylo.feature.medicine.presentation.resources.medicine_taken
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The week in the app's order (it starts on Sunday). */
internal val weekDays: List<DayOfWeek> =
    (0 until 7).map { DayOfWeek.entries[(AppConfig.firstDayOfWeek.ordinal + it) % 7] }

internal fun DayOfWeek.narrow(): StringResource = when (this) {
    DayOfWeek.SUNDAY -> Res.string.medicine_day_narrow_sun
    DayOfWeek.MONDAY -> Res.string.medicine_day_narrow_mon
    DayOfWeek.TUESDAY -> Res.string.medicine_day_narrow_tue
    DayOfWeek.WEDNESDAY -> Res.string.medicine_day_narrow_wed
    DayOfWeek.THURSDAY -> Res.string.medicine_day_narrow_thu
    DayOfWeek.FRIDAY -> Res.string.medicine_day_narrow_fri
    DayOfWeek.SATURDAY -> Res.string.medicine_day_narrow_sat
}

internal fun DayOfWeek.short(): StringResource = when (this) {
    DayOfWeek.SUNDAY -> Res.string.medicine_day_short_sun
    DayOfWeek.MONDAY -> Res.string.medicine_day_short_mon
    DayOfWeek.TUESDAY -> Res.string.medicine_day_short_tue
    DayOfWeek.WEDNESDAY -> Res.string.medicine_day_short_wed
    DayOfWeek.THURSDAY -> Res.string.medicine_day_short_thu
    DayOfWeek.FRIDAY -> Res.string.medicine_day_short_fri
    DayOfWeek.SATURDAY -> Res.string.medicine_day_short_sat
}

internal fun DayOfWeek.full(): StringResource = when (this) {
    DayOfWeek.SUNDAY -> Res.string.medicine_day_full_sun
    DayOfWeek.MONDAY -> Res.string.medicine_day_full_mon
    DayOfWeek.TUESDAY -> Res.string.medicine_day_full_tue
    DayOfWeek.WEDNESDAY -> Res.string.medicine_day_full_wed
    DayOfWeek.THURSDAY -> Res.string.medicine_day_full_thu
    DayOfWeek.FRIDAY -> Res.string.medicine_day_full_fri
    DayOfWeek.SATURDAY -> Res.string.medicine_day_full_sat
}

/** "Taken", "Missed"...; null when there is nothing to say yet. */
@Composable
internal fun DoseState.label(): String? = when (this) {
    DoseState.Taken -> stringResource(Res.string.medicine_taken)
    DoseState.Skipped -> stringResource(Res.string.medicine_skipped)
    DoseState.Missed -> stringResource(Res.string.medicine_missed)
    DoseState.Due -> stringResource(Res.string.medicine_due)
    DoseState.Upcoming -> null
}

@Composable
internal fun LocalTime.text(): String = dayloTimeText(hour, minute)

/** "8:00 AM, 8:00 PM". */
@Composable
internal fun List<LocalTime>.text(): String = map { it.text() }.joinToString(stringResource(Res.string.medicine_separator))

/** "Every day" or "Sun, Tue, Thu". */
@Composable
internal fun Set<DayOfWeek>.text(): String =
    if (size == 7) {
        stringResource(Res.string.medicine_every_day)
    } else {
        weekDays.filter { it in this }.map { stringResource(it.short()) }.joinToString(stringResource(Res.string.medicine_separator))
    }

/** A small text button, for quiet actions such as Undo. */
@Composable
internal fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, description: String? = null) {
    Box(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        DayloText(text, style = Daylo.type.label, color = Daylo.colors.textMuted, maxLines = 1)
    }
}
