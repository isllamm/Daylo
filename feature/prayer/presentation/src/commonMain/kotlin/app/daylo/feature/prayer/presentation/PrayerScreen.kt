package app.daylo.feature.prayer.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.HijriDate
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloFoilStyle
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloRollingNumber
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloBreathing
import app.daylo.core.designsystem.component.dayloConfetti
import app.daylo.core.designsystem.component.dayloFoil
import app.daylo.core.designsystem.component.dayloGlowBorder
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.dayloShockwave
import app.daylo.core.designsystem.component.dayloTextShine
import app.daylo.core.designsystem.component.dayloTilt
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.designsystem.component.rememberDayloConfettiState
import app.daylo.core.designsystem.component.rememberDayloShockwaveState
import app.daylo.core.designsystem.component.rememberDayloTiltState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.designsystem.theme.rememberDayloHaptics
import app.daylo.core.designsystem.theme.tabular
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerTimeSlot
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.rules.QiblaCalculator
import app.daylo.feature.prayer.presentation.resources.Res
import app.daylo.feature.prayer.presentation.resources.prayer_action_stop
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_after_prayer
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_all_done_body
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_all_done_title
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_completed_post_toast
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_completed_toast
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_completed_today
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_count
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_evening
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_mark_done
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_morning
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_next
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_post_prayer
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_prev
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_reset
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_sleep
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_step
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_tap
import app.daylo.feature.prayer.presentation.resources.prayer_adhkar_title
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_adjust
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_muted_body
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_muted_title
import app.daylo.feature.prayer.presentation.resources.prayer_qibla_bearing
import app.daylo.feature.prayer.presentation.resources.prayer_qibla_distance
import app.daylo.feature.prayer.presentation.resources.prayer_qibla_live
import app.daylo.feature.prayer.presentation.resources.prayer_qibla_static
import app.daylo.feature.prayer.presentation.resources.prayer_qibla_title
import app.daylo.feature.prayer.presentation.resources.prayer_cycle_alert_cd
import app.daylo.feature.prayer.presentation.resources.prayer_mark_prayed
import app.daylo.feature.prayer.presentation.resources.prayer_next_day
import app.daylo.feature.prayer.presentation.resources.prayer_next_label
import app.daylo.feature.prayer.presentation.resources.prayer_notifications_off_body
import app.daylo.feature.prayer.presentation.resources.prayer_notifications_off_title
import app.daylo.feature.prayer.presentation.resources.prayer_prayed_done
import app.daylo.feature.prayer.presentation.resources.prayer_prayed_progress
import app.daylo.feature.prayer.presentation.resources.prayer_prev_day
import app.daylo.feature.prayer.presentation.resources.prayer_remaining_in
import app.daylo.feature.prayer.presentation.resources.prayer_settings_open
import app.daylo.feature.prayer.presentation.resources.prayer_silent_ready_note
import app.daylo.feature.prayer.presentation.resources.prayer_stop_takbeer
import app.daylo.feature.prayer.presentation.resources.prayer_test_body
import app.daylo.feature.prayer.presentation.resources.prayer_test_started
import app.daylo.feature.prayer.presentation.resources.prayer_test_takbeer
import app.daylo.feature.prayer.presentation.resources.prayer_test_title
import app.daylo.feature.prayer.presentation.resources.prayer_title
import app.daylo.feature.prayer.presentation.resources.prayer_toast_mode
import app.daylo.feature.prayer.presentation.resources.prayer_toast_prayed
import app.daylo.feature.prayer.presentation.resources.prayer_toast_unprayed
import app.daylo.feature.prayer.presentation.resources.prayer_today
import app.daylo.feature.prayer.presentation.resources.prayer_tomorrow
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PrayerRoute(
    onOpenSettings: () -> Unit,
    viewModel: PrayerViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    var adhkarDoneTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(PrayerIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PrayerEffect.OpenSettings -> onOpenSettings()
            is PrayerEffect.AlertModeChanged -> {
                val prayer = getString(effect.prayer.titleRes())
                val mode = getString(effect.mode.labelRes())
                toast.show(getString(Res.string.prayer_toast_mode, prayer, mode))
            }
            is PrayerEffect.PrayedToggled -> {
                val prayer = getString(effect.prayer.titleRes())
                val res = if (effect.prayed) Res.string.prayer_toast_prayed else Res.string.prayer_toast_unprayed
                toast.show(getString(res, prayer))
            }
            is PrayerEffect.AdhkarCompleted -> {
                adhkarDoneTick++
                val message = if (effect.collection == AdhkarCollection.PostPrayer && effect.prayer != null) {
                    getString(Res.string.prayer_adhkar_completed_post_toast, getString(effect.prayer.titleRes()))
                } else {
                    getString(Res.string.prayer_adhkar_completed_toast, getString(effect.collection.labelRes()))
                }
                toast.show(message)
            }
            PrayerEffect.TestAlertStarted -> toast.show(getString(Res.string.prayer_test_started))
        }
    }
    PrayerScreen(state, viewModel::onIntent, adhkarDoneTick = adhkarDoneTick)
}

@Composable
fun PrayerScreen(
    state: PrayerState,
    onIntent: (PrayerIntent) -> Unit,
    modifier: Modifier = Modifier,
    adhkarDoneTick: Int = 0,
) {
    val language = LocalAppLocale.current
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isArabic = language.lowercase().startsWith("ar")
    val summary = state.summary
    val cityLabel = summary?.let { if (isArabic) it.cityNameAr else it.cityNameEn }

    val confetti = rememberDayloConfettiState()
    val heroWave = rememberDayloShockwaveState()
    val prayedCount = summary?.prayedCount ?: 0
    val obligatoryCount = summary?.obligatoryCount ?: 5
    var prevPrayed by remember { mutableIntStateOf(prayedCount) }
    LaunchedEffect(prayedCount, obligatoryCount) {
        if (prayedCount > prevPrayed && prayedCount >= obligatoryCount && obligatoryCount > 0) {
            confetti.celebrate()
        }
        prevPrayed = prayedCount
    }
    LaunchedEffect(adhkarDoneTick) {
        if (adhkarDoneTick > 0) confetti.burst()
    }

    Box(modifier.fillMaxSize().dayloConfetti(confetti)) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloScreenHeader(
                title = stringResource(Res.string.prayer_title),
                overline = cityLabel,
                trailing = {
                    DayloIconButton(
                        icon = DayloIcons.Settings,
                        contentDescription = stringResource(Res.string.prayer_settings_open),
                        onClick = { onIntent(PrayerIntent.OpenSettings) },
                    )
                },
            )
        }

        val alarmStatus = state.alarmStatus
        if (alarmStatus != null && !alarmStatus.notificationsAllowed) {
            item {
                DayloCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        DayloIconSquare(DayloIcons.Alarm, DayloPalette.Yellow)
                        Column(Modifier.weight(1f)) {
                            DayloText(stringResource(Res.string.prayer_notifications_off_title), style = Daylo.type.heading)
                            DayloText(stringResource(Res.string.prayer_notifications_off_body), color = Daylo.colors.textMuted)
                        }
                    }
                }
            }
        }

        if (alarmStatus != null && alarmStatus.alarmVolumePercent == 0) {
            item {
                DayloCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            DayloIconSquare(DayloIcons.Alarm, DayloPalette.Yellow)
                            Column(Modifier.weight(1f)) {
                                DayloText(stringResource(Res.string.prayer_alarm_volume_muted_title), style = Daylo.type.heading)
                                DayloText(stringResource(Res.string.prayer_alarm_volume_muted_body), color = Daylo.colors.textMuted)
                            }
                        }
                        DayloPillButton(
                            text = stringResource(Res.string.prayer_alarm_volume_adjust),
                            onClick = { onIntent(PrayerIntent.OpenAlarmVolume) },
                            color = DayloPalette.Yellow,
                            compact = true,
                        )
                    }
                }
            }
        }

        if (state.loading && summary == null) {
            item { DayloLoadingCards(count = 3) }
        } else if (summary != null) {
            item {
                PrayerHeroTile(
                    summary = summary,
                    hours = state.countdownHours,
                    minutes = state.countdownMinutes,
                    seconds = state.countdownSeconds,
                    shockwave = heroWave,
                    testing = state.testingAlert,
                    silentReadyNote = if (alarmStatus?.isRingerSilent == true && alarmStatus.alarmVolumePercent > 0) {
                        stringResource(Res.string.prayer_silent_ready_note, numbers(alarmStatus.alarmVolumePercent.toLong()))
                    } else {
                        null
                    },
                    onStop = { onIntent(PrayerIntent.StopAlert) },
                )
            }

            item {
                val hijri = remember(summary.date) { HijriDate.fromGregorian(summary.date) }
                DateBar(
                    dateText = DayloFormat.longDate(summary.date, language),
                    hijriText = if (isArabic) hijri.formatAr(numbers) else hijri.formatEn(),
                    isToday = state.isToday,
                    onPrevious = { onIntent(PrayerIntent.PreviousDay) },
                    onNext = { onIntent(PrayerIntent.NextDay) },
                    onToday = { onIntent(PrayerIntent.GoToday) },
                )
            }

            items(summary.slots, key = { it.prayer.name }) { slot ->
                val isUpcoming = state.isToday &&
                    summary.next?.date == summary.date &&
                    summary.next?.prayer == slot.prayer
                PrayerSlotRow(
                    slot = slot,
                    mode = state.settings.alertModeFor(slot.prayer),
                    isNext = isUpcoming,
                    onTogglePrayed = {
                        heroWave.trigger()
                        onIntent(PrayerIntent.TogglePrayed(slot.prayer))
                    },
                    onCycleAlert = { onIntent(PrayerIntent.CycleAlertMode(slot.prayer)) },
                )
            }

            item { DayloSectionLabel(stringResource(Res.string.prayer_qibla_title)) }
            item {
                QiblaCompassCard(
                    latitude = state.settings.latitude,
                    longitude = state.settings.longitude,
                )
            }

            item { DayloSectionLabel(stringResource(Res.string.prayer_adhkar_title)) }
            item {
                AdhkarDeckCard(
                    state = state,
                    isArabic = isArabic,
                    onIntent = onIntent,
                )
            }
        }
    }
    }
}

@Composable
private fun PrayerHeroTile(
    summary: PrayerDaySummary,
    hours: Int,
    minutes: Int,
    seconds: Int,
    shockwave: app.daylo.core.designsystem.component.DayloShockwaveState,
    testing: Boolean,
    silentReadyNote: String?,
    onStop: () -> Unit,
) {
    val numbers = LocalDayloNumbers.current
    val next = summary.next
    val accent = DayloSection.Prayer.accent()
    val allPrayed = summary.prayedCount >= summary.obligatoryCount && summary.obligatoryCount > 0
    val formatTwo: (Long) -> String = { v -> numbers.padTwo(v.toInt()) }
    val tilt = rememberDayloTiltState()
    DayloTile(
        color = accent,
        modifier = Modifier
            .dayloShockwave(shockwave)
            .dayloGlowBorder(
                shape = DayloShapes.tile,
                colors = listOf(accent, Daylo.colors.amber, accent),
                enabled = allPrayed || testing,
            )
            .dayloTilt(tilt, subtle = true)
            .dayloFoil(tilt, style = DayloFoilStyle.Prism, intensity = 0.22f, enabled = true),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DayloText(stringResource(Res.string.prayer_next_label), style = Daylo.type.label, color = Daylo.colors.textMuted)
            if (next != null && next.date != summary.date) {
                DayloChip(stringResource(Res.string.prayer_tomorrow), accent)
            }
            Box(Modifier.weight(1f))
            DayloChip(
                text = stringResource(
                    Res.string.prayer_prayed_progress,
                    numbers(summary.prayedCount.toLong()),
                    numbers(summary.obligatoryCount.toLong()),
                ),
                color = accent,
            )
        }
        if (next != null) {
            val prayerTitle = stringResource(next.prayer.titleRes())
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DayloText(
                        text = prayerTitle,
                        style = Daylo.type.title.merge(fontSize = 26.sp, lineHeight = 32.sp),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 26.sp, stepSize = 0.5.sp),
                        modifier = Modifier.dayloTextShine(enabled = true),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        DayloText(
                            text = stringResource(Res.string.prayer_remaining_in, "").trimEnd() + " ",
                            style = Daylo.type.label,
                            color = Daylo.colors.textMuted,
                        )
                        DayloRollingNumber(value = hours.toLong(), style = Daylo.type.label.tabular, color = Daylo.colors.text, format = formatTwo)
                        DayloText(":", style = Daylo.type.label, color = Daylo.colors.textMuted)
                        DayloRollingNumber(value = minutes.toLong(), style = Daylo.type.label.tabular, color = Daylo.colors.text, format = formatTwo)
                        DayloText(":", style = Daylo.type.label, color = Daylo.colors.textMuted)
                        DayloRollingNumber(value = seconds.toLong(), style = Daylo.type.label.tabular, color = Daylo.colors.text, format = formatTwo)
                    }
                }
                DayloText(
                    text = dayloTimeText(next.time.hour, next.time.minute),
                    style = Daylo.type.title.merge(fontSize = 22.sp, lineHeight = 28.sp).tabular,
                    color = accent,
                    maxLines = 1,
                )
            }
        }
        if (silentReadyNote != null) {
            DayloText(
                text = silentReadyNote,
                style = Daylo.type.caption,
                color = Daylo.colors.textMuted,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (testing) {
            DayloPillButton(
                text = stringResource(Res.string.prayer_stop_takbeer),
                onClick = onStop,
                icon = DayloIcons.Alarm,
                color = Daylo.colors.rose,
                compact = true,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun DateBar(
    dateText: String,
    hijriText: String,
    isToday: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
) {
    DayloCard {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DayloIconButton(
                icon = DayloIcons.ChevronBack,
                contentDescription = stringResource(Res.string.prayer_prev_day),
                onClick = onPrevious,
                color = Daylo.colors.surfaceAlt,
            )
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                DayloText(dateText, style = Daylo.type.heading, maxLines = 1)
                DayloText(hijriText, style = Daylo.type.caption, color = Daylo.colors.sage, maxLines = 1)
                if (!isToday) {
                    DayloPillButton(
                        text = stringResource(Res.string.prayer_today),
                        onClick = onToday,
                        color = DayloSection.Prayer.color,
                        compact = true,
                    )
                }
            }
            DayloIconButton(
                icon = DayloIcons.Chevron,
                contentDescription = stringResource(Res.string.prayer_next_day),
                onClick = onNext,
                color = Daylo.colors.surfaceAlt,
            )
        }
    }
}

@Composable
private fun QiblaCompassCard(
    latitude: Double,
    longitude: Double,
) {
    val numbers = LocalDayloNumbers.current
    val heading = rememberCompassHeading()
    val info = remember(latitude, longitude) { QiblaCalculator.compute(latitude, longitude) }
    val bearingInt = info.bearingDegrees.toInt()
    val needleAngle = if (heading != null) {
        ((info.bearingDegrees.toFloat() - heading) + 360f) % 360f
    } else {
        info.bearingDegrees.toFloat()
    }
    val ringColor = Daylo.colors.line
    val northColor = Daylo.colors.textMuted
    val needleColor = Daylo.colors.amber

    DayloCard {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Canvas(Modifier.size(84.dp).dayloBreathing(enabled = heading != null)) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = ringColor, radius = radius - 4.dp.toPx(), style = Stroke(width = 2.dp.toPx()))
                // Cardinal ticks (N/E/S/W)
                listOf(0f, 90f, 180f, 270f).forEach { deg ->
                    rotate(degrees = deg - (heading ?: 0f), pivot = center) {
                        drawLine(
                            color = if (deg == 0f) needleColor else northColor,
                            start = Offset(center.x, center.y - radius + 6.dp.toPx()),
                            end = Offset(center.x, center.y - radius + 14.dp.toPx()),
                            strokeWidth = if (deg == 0f) 3.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                // Qibla needle pointing toward Makkah
                rotate(degrees = needleAngle, pivot = center) {
                    drawLine(
                        color = needleColor,
                        start = Offset(center.x, center.y + 8.dp.toPx()),
                        end = Offset(center.x, center.y - radius + 14.dp.toPx()),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = needleColor,
                        radius = 5.dp.toPx(),
                        center = Offset(center.x, center.y - radius + 14.dp.toPx()),
                    )
                }
                drawCircle(color = needleColor, radius = 3.5.dp.toPx(), center = center)
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DayloChip(
                    text = stringResource(if (heading != null) Res.string.prayer_qibla_live else Res.string.prayer_qibla_static),
                    color = if (heading != null) Daylo.colors.sage else Daylo.colors.amber,
                )
                DayloText(
                    text = stringResource(Res.string.prayer_qibla_bearing, numbers(bearingInt.toLong())),
                    style = Daylo.type.heading,
                )
                DayloText(
                    text = stringResource(Res.string.prayer_qibla_distance, numbers(info.distanceKm.toLong())),
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun AdhkarDeckCard(
    state: PrayerState,
    isArabic: Boolean,
    onIntent: (PrayerIntent) -> Unit,
) {
    val numbers = LocalDayloNumbers.current
    val haptics = rememberDayloHaptics()
    val accent = Daylo.colors.sage
    val activeCollection = state.adhkarCollection
    val dhikr = state.currentDhikr
    val progress = state.adhkarProgress

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (activeCollection != null && dhikr != null) {
            val countProgress = state.adhkarCount.toFloat() / dhikr.targetCount.coerceAtLeast(1).toFloat()
            DayloTile(color = accent) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.visibleAdhkarCollections.forEach { collection ->
                            val label = if (collection == AdhkarCollection.PostPrayer && state.pendingPostPrayer != null) {
                                stringResource(Res.string.prayer_adhkar_after_prayer, stringResource(state.pendingPostPrayer.titleRes()))
                            } else {
                                stringResource(collection.labelRes())
                            }
                            DayloChoiceChip(
                                text = label,
                                selected = activeCollection == collection,
                                onClick = { onIntent(PrayerIntent.SelectAdhkarCollection(collection)) },
                                color = accent,
                            )
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val stepText = stringResource(
                            Res.string.prayer_adhkar_step,
                            numbers((state.adhkarIndex + 1).toLong()),
                            numbers(state.adhkarItems.size.toLong()),
                        )
                        DayloText(stepText, style = Daylo.type.caption, color = Daylo.colors.textMuted)
                        if (activeCollection == AdhkarCollection.PostPrayer && state.pendingPostPrayer != null) {
                            DayloChip(
                                stringResource(Res.string.prayer_adhkar_after_prayer, stringResource(state.pendingPostPrayer.titleRes())),
                                accent,
                            )
                        }
                    }

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .dayloPop(state.adhkarPopToggle, listOf(accent, Daylo.colors.amber))
                            .clickable {
                                haptics.tick()
                                onIntent(PrayerIntent.TapDhikr)
                            }
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DayloText(
                            text = dhikr.arabic,
                            style = Daylo.type.title,
                            textAlign = TextAlign.Center,
                        )
                        if (!isArabic) {
                            DayloText(
                                text = dhikr.translationEn,
                                style = Daylo.type.caption,
                                color = Daylo.colors.textMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                        DayloText(
                            text = stringResource(
                                Res.string.prayer_adhkar_count,
                                numbers(state.adhkarCount.toLong()),
                                numbers(dhikr.targetCount.toLong()),
                            ),
                            style = Daylo.type.heading,
                            color = accent,
                        )
                    }

                    DayloProgressBar(progress = countProgress, color = accent)

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DayloIconButton(
                            icon = DayloIcons.ChevronBack,
                            contentDescription = stringResource(Res.string.prayer_adhkar_prev),
                            onClick = { onIntent(PrayerIntent.PrevDhikr) },
                            color = Daylo.colors.surfaceAlt,
                        )
                        DayloPillButton(
                            text = stringResource(Res.string.prayer_adhkar_tap),
                            onClick = {
                                haptics.tick()
                                onIntent(PrayerIntent.TapDhikr)
                            },
                            color = accent,
                            modifier = Modifier.weight(1f),
                        )
                        DayloIconButton(
                            icon = DayloIcons.Chevron,
                            contentDescription = stringResource(Res.string.prayer_adhkar_next),
                            onClick = { onIntent(PrayerIntent.NextDhikr) },
                            color = Daylo.colors.surfaceAlt,
                        )
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DayloPillButton(
                            text = stringResource(Res.string.prayer_adhkar_mark_done),
                            onClick = {
                                haptics.confirm()
                                onIntent(PrayerIntent.CompleteCurrentAdhkar)
                            },
                            icon = DayloIcons.Check,
                            color = Daylo.colors.surfaceAlt,
                            compact = true,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.adhkarCount > 0) {
                            DayloPillButton(
                                text = stringResource(Res.string.prayer_adhkar_reset),
                                onClick = { onIntent(PrayerIntent.ResetDhikr) },
                                color = Daylo.colors.surfaceAlt,
                                compact = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        } else {
            DayloCard {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DayloIconSquare(DayloIcons.Check, accent, size = 40.dp, iconSize = 20.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        DayloText(stringResource(Res.string.prayer_adhkar_all_done_title), style = Daylo.type.heading)
                        DayloText(
                            stringResource(Res.string.prayer_adhkar_all_done_body),
                            style = Daylo.type.caption,
                            color = Daylo.colors.textMuted,
                        )
                    }
                }
            }
        }

        if (progress != null && progress.anyDone) {
            DayloCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayloText(
                        stringResource(Res.string.prayer_adhkar_completed_today),
                        style = Daylo.type.caption,
                        color = Daylo.colors.textMuted,
                    )
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (progress.morningDone) {
                            CompletedAdhkarChip(stringResource(Res.string.prayer_adhkar_morning), accent) {
                                onIntent(PrayerIntent.ReopenAdhkar(AdhkarCollection.Morning))
                            }
                        }
                        if (progress.eveningDone) {
                            CompletedAdhkarChip(stringResource(Res.string.prayer_adhkar_evening), accent) {
                                onIntent(PrayerIntent.ReopenAdhkar(AdhkarCollection.Evening))
                            }
                        }
                        if (progress.sleepDone) {
                            CompletedAdhkarChip(stringResource(Res.string.prayer_adhkar_sleep), accent) {
                                onIntent(PrayerIntent.ReopenAdhkar(AdhkarCollection.Sleep))
                            }
                        }
                        progress.completedPostPrayers
                            .sortedBy { it.ordinal }
                            .forEach { prayer ->
                                val label = stringResource(Res.string.prayer_adhkar_after_prayer, stringResource(prayer.titleRes()))
                                CompletedAdhkarChip(label, accent) {
                                    onIntent(PrayerIntent.ReopenAdhkar(AdhkarCollection.PostPrayer, prayer))
                                }
                            }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedAdhkarChip(
    label: String,
    color: Color,
    onReopen: () -> Unit,
) {
    Row(
        Modifier
            .clip(DayloShapes.chip)
            .background(color.copy(alpha = if (Daylo.colors.isDark) 0.16f else 0.11f))
            .border(1.dp, color.copy(alpha = 0.28f), DayloShapes.chip)
            .clickable(role = Role.Button, onClick = onReopen)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DayloIcon(DayloIcons.Check, contentDescription = null, tint = color, size = 14.dp)
        DayloText(label, style = Daylo.type.caption, color = color, maxLines = 1)
    }
}

private fun AdhkarCollection.labelRes() = when (this) {
    AdhkarCollection.Morning -> Res.string.prayer_adhkar_morning
    AdhkarCollection.Evening -> Res.string.prayer_adhkar_evening
    AdhkarCollection.PostPrayer -> Res.string.prayer_adhkar_post_prayer
    AdhkarCollection.Sleep -> Res.string.prayer_adhkar_sleep
}

@Composable
private fun PrayerSlotRow(
    slot: PrayerTimeSlot,
    mode: PrayerAlertMode,
    isNext: Boolean,
    onTogglePrayed: () -> Unit,
    onCycleAlert: () -> Unit,
) {
    val name = stringResource(slot.prayer.titleRes())
    val cycleCd = stringResource(Res.string.prayer_cycle_alert_cd, name)
    val prayedCd = stringResource(if (slot.prayed) Res.string.prayer_prayed_done else Res.string.prayer_mark_prayed)
    val haptics = rememberDayloHaptics()
    DayloCard(onClick = if (slot.prayer.isObligatory) onTogglePrayed else null) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DayloIconSquare(
                icon = if (isNext) DayloIcons.Prayer else DayloIcons.Clock,
                color = if (isNext) DayloSection.Prayer.color else Daylo.colors.textMuted,
                size = 40.dp,
                iconSize = 20.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayloText(name, style = Daylo.type.heading, maxLines = 1)
                    if (isNext) {
                        DayloChip(stringResource(Res.string.prayer_next_label), DayloSection.Prayer.color)
                    }
                }
                DayloText(
                    text = dayloTimeText(slot.time.hour, slot.time.minute) + " · " + stringResource(mode.labelRes(short = true)),
                    style = Daylo.type.caption,
                    color = if (mode == PrayerAlertMode.AlarmBypassSilent) Daylo.colors.text else Daylo.colors.textMuted,
                    maxLines = 1,
                )
            }
            if (slot.prayer.isObligatory) {
                Box(
                    Modifier
                        .size(38.dp)
                        .dayloPop(slot.prayed, listOf(Daylo.colors.sage, Daylo.colors.amber))
                        .clip(CircleShape)
                        .background(if (slot.prayed) Daylo.colors.sage else Color.Transparent)
                        .border(1.5.dp, if (slot.prayed) Daylo.colors.sage else Daylo.colors.textMuted, CircleShape)
                        .clickable(role = Role.Checkbox) {
                            haptics.confirm()
                            onTogglePrayed()
                        }
                        .semantics { contentDescription = "$name: $prayedCd" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (slot.prayed) {
                        DayloIcon(DayloIcons.Check, contentDescription = null, tint = DayloPalette.White, size = 18.dp)
                    }
                }
            }
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        when (mode) {
                            PrayerAlertMode.AlarmBypassSilent -> DayloSection.Prayer.color.copy(alpha = if (Daylo.colors.isDark) 0.24f else 0.16f)
                            PrayerAlertMode.Normal -> Daylo.colors.surfaceAlt
                            PrayerAlertMode.Off -> Color.Transparent
                        },
                    )
                    .border(
                        1.dp,
                        when (mode) {
                            PrayerAlertMode.AlarmBypassSilent -> DayloSection.Prayer.color.copy(alpha = 0.45f)
                            PrayerAlertMode.Normal -> Daylo.colors.line
                            PrayerAlertMode.Off -> Daylo.colors.line
                        },
                        CircleShape,
                    )
                    .clickable(role = Role.Button, onClick = onCycleAlert)
                    .semantics { contentDescription = cycleCd },
                contentAlignment = Alignment.Center,
            ) {
                DayloIcon(
                    icon = DayloIcons.Alarm,
                    contentDescription = null,
                    tint = when (mode) {
                        PrayerAlertMode.AlarmBypassSilent -> DayloSection.Prayer.color
                        PrayerAlertMode.Normal -> Daylo.colors.text
                        PrayerAlertMode.Off -> Daylo.colors.textMuted
                    },
                    size = 18.dp,
                )
            }
        }
    }
}
