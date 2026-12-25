package app.daylo.shared.alerts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.designsystem.component.DayloGlassState
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.dayloDisintegrate
import app.daylo.core.designsystem.component.dayloGlowBorder
import app.daylo.core.designsystem.component.dayloLiquidGlass
import app.daylo.core.designsystem.component.dayloPressScale
import app.daylo.core.designsystem.component.dayloPulse
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.alert_dismiss
import app.daylo.shared.resources.alert_due_now
import app.daylo.shared.resources.alert_take
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

internal fun dueDoseKey(date: LocalDate, dose: PlannedDose): String =
    "$date|${dose.medicineId}|${dose.time}"

internal fun pickDueDose(
    day: MedicineDay,
    now: LocalTime,
    dismissed: Set<String>,
): PlannedDose? = day.doses
    .filter { it.status == DoseStatus.Open && it.time <= now && dueDoseKey(day.date, it) !in dismissed }
    .sortedWith(compareByDescending<PlannedDose> { it.strongAlert }.thenBy { it.time }.thenBy { it.name.lowercase() })
    .firstOrNull()

/**
 * Proactive, 100% local banner shown above the tab bar on root tabs when a dose is due now.
 * Lets the user mark a due dose taken in one tap from any tab without waiting for notifications or network.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun DueDoseBannerHost(
    visible: Boolean,
    glass: DayloGlassState,
    onOpenMedicine: () -> Unit,
    onTakenToast: suspend (String) -> Unit,
    modifier: Modifier = Modifier,
    medicineToday: MedicineToday = koinInject(),
    clock: AppClock = koinInject(),
) {
    if (!visible) return

    val scope = rememberCoroutineScope()
    var now by remember { mutableStateOf(clock.localNow()) }
    var todayDay by remember { mutableStateOf<MedicineDay?>(null) }
    var dismissed by remember { mutableStateOf(emptySet<String>()) }
    var marking by remember { mutableStateOf(false) }

    LaunchedEffect(clock) {
        while (true) {
            now = clock.localNow()
            delay(30.seconds)
        }
    }

    LaunchedEffect(medicineToday, now.date) {
        val currentDate = now.date
        flow<LocalDate> { emit(currentDate) }
            .distinctUntilChanged()
            .flatMapLatest { date -> medicineToday.observeDay(date) }
            .collect { day -> todayDay = day }
    }

    val day = todayDay?.takeIf { it.date == now.date } ?: return
    val due = pickDueDose(day, now.time, dismissed) ?: return
    val accent = if (due.strongAlert) DayloPalette.Yellow else DayloSection.Medicine.color

    DueDoseBanner(
        dose = due,
        accent = accent,
        glass = glass,
        busy = marking,
        onOpen = onOpenMedicine,
        onTake = {
            if (!marking) {
                marking = true
                scope.launch {
                    try {
                        medicineToday.markTaken(due.medicineId, day.date, due.time)
                        onTakenToast(due.name)
                    } finally {
                        marking = false
                    }
                }
            }
        },
        onDismiss = { dismissed = dismissed + dueDoseKey(day.date, due) },
        modifier = modifier,
    )
}

@Composable
private fun DueDoseBanner(
    dose: PlannedDose,
    accent: androidx.compose.ui.graphics.Color,
    glass: DayloGlassState,
    busy: Boolean,
    onOpen: () -> Unit,
    onTake: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val time = dayloTimeText(dose.time.hour, dose.time.minute)
    val subtitle = listOfNotNull(
        stringResource(Res.string.alert_due_now),
        time,
        dose.dose.ifBlank { null },
    ).joinToString(" · ")
    val dissolve = remember(dose.medicineId, dose.time) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val tint = Daylo.colors.surface.copy(alpha = if (Daylo.colors.isDark) 0.70f else 0.80f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .dayloDisintegrate { dissolve.value }
            .dayloGlowBorder(
                shape = DayloShapes.card,
                colors = listOf(accent, Daylo.colors.amber, accent),
                enabled = dose.strongAlert,
            )
            .dayloPressScale(interactionSource, pressedScale = 0.98f)
            .dayloLiquidGlass(glass, DayloShapes.card, tint = tint)
            .border(1.dp, Daylo.colors.line, DayloShapes.card)
            .clip(DayloShapes.card)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onOpen)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DayloIconSquare(
                icon = if (dose.strongAlert) DayloIcons.Alarm else DayloIcons.Pill,
                color = accent,
                modifier = Modifier.dayloPulse(),
                size = 38.dp,
                iconSize = 20.dp,
            )
            Column(Modifier.weight(1f)) {
                DayloText(dose.name, style = Daylo.type.heading, maxLines = 1)
                DayloText(subtitle, style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1)
            }
            DayloPillButton(
                text = stringResource(Res.string.alert_take),
                onClick = onTake,
                color = accent,
                compact = true,
                enabled = !busy,
            )
            DayloIconButton(
                icon = DayloIcons.Close,
                contentDescription = stringResource(Res.string.alert_dismiss),
                onClick = {
                    scope.launch {
                        dissolve.animateTo(1f, tween(650))
                        onDismiss()
                    }
                },
                modifier = Modifier.padding(start = 2.dp),
            )
        }
    }
}
