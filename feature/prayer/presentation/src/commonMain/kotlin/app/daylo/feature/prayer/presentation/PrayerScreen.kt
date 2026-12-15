package app.daylo.feature.prayer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerTimeSlot
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.presentation.resources.Res
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_adjust
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_muted_body
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_muted_title
import app.daylo.feature.prayer.presentation.resources.prayer_action_stop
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
            PrayerEffect.TestAlertStarted -> toast.show(getString(Res.string.prayer_test_started))
        }
    }
    PrayerScreen(state, viewModel::onIntent)
}

@Composable
fun PrayerScreen(
    state: PrayerState,
    onIntent: (PrayerIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isArabic = language.lowercase().startsWith("ar")
    val summary = state.summary
    val cityLabel = summary?.let { if (isArabic) it.cityNameAr else it.cityNameEn }

    val testTitle = stringResource(Res.string.prayer_test_title)
    val testBody = stringResource(Res.string.prayer_test_body)
    val stopLabel = stringResource(Res.string.prayer_action_stop)

    LazyColumn(
        modifier.fillMaxSize(),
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

        if (summary != null) {
            item {
                PrayerHeroTile(
                    summary = summary,
                    countdown = numbers.padTwo(state.countdownHours) + ":" +
                        numbers.padTwo(state.countdownMinutes) + ":" +
                        numbers.padTwo(state.countdownSeconds),
                    testing = state.testingAlert,
                    silentReadyNote = if (alarmStatus?.isRingerSilent == true && alarmStatus.alarmVolumePercent > 0) {
                        stringResource(Res.string.prayer_silent_ready_note, numbers(alarmStatus.alarmVolumePercent.toLong()))
                    } else {
                        null
                    },
                    onTest = { onIntent(PrayerIntent.TestTakbeer(testTitle, testBody, stopLabel)) },
                    onStop = { onIntent(PrayerIntent.StopAlert) },
                )
            }

            item {
                DateBar(
                    dateText = DayloFormat.longDate(summary.date, language),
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
                    onTogglePrayed = { onIntent(PrayerIntent.TogglePrayed(slot.prayer)) },
                    onCycleAlert = { onIntent(PrayerIntent.CycleAlertMode(slot.prayer)) },
                )
            }
        }
    }
}

@Composable
private fun PrayerHeroTile(
    summary: PrayerDaySummary,
    countdown: String,
    testing: Boolean,
    silentReadyNote: String?,
    onTest: () -> Unit,
    onStop: () -> Unit,
) {
    val numbers = LocalDayloNumbers.current
    val next = summary.next
    DayloTile(color = DayloSection.Prayer.color) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            DayloText(stringResource(Res.string.prayer_next_label), style = Daylo.type.label)
            DayloChip(
                text = stringResource(
                    Res.string.prayer_prayed_progress,
                    numbers(summary.prayedCount.toLong()),
                    numbers(summary.obligatoryCount.toLong()),
                ),
                color = DayloPalette.White.copy(alpha = 0.72f),
            )
        }
        if (next != null) {
            val prayerTitle = stringResource(next.prayer.titleRes())
            val title = if (next.date != summary.date) {
                prayerTitle + " (" + stringResource(Res.string.prayer_tomorrow) + ")"
            } else {
                prayerTitle
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DayloText(title, style = Daylo.type.display, maxLines = 1)
                DayloText(dayloTimeText(next.time.hour, next.time.minute), style = Daylo.type.title, maxLines = 1)
            }
            DayloText(
                text = stringResource(Res.string.prayer_remaining_in, countdown),
                style = Daylo.type.heading,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (silentReadyNote != null) {
            DayloText(
                text = silentReadyNote,
                style = Daylo.type.caption,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        FlowRow(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DayloPillButton(
                text = stringResource(if (testing) Res.string.prayer_stop_takbeer else Res.string.prayer_test_takbeer),
                onClick = if (testing) onStop else onTest,
                icon = DayloIcons.Alarm,
                color = if (testing) DayloPalette.Coral else DayloPalette.White,
                compact = true,
            )
        }
    }
}

@Composable
private fun DateBar(
    dateText: String,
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DayloText(dateText, style = Daylo.type.heading, maxLines = 1)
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
private fun PrayerSlotRow(
    slot: PrayerTimeSlot,
    mode: PrayerAlertMode,
    isNext: Boolean,
    onTogglePrayed: () -> Unit,
    onCycleAlert: () -> Unit,
) {
    val name = stringResource(slot.prayer.titleRes())
    val cycleCd = stringResource(Res.string.prayer_cycle_alert_cd, name)
    DayloCard(onClick = if (slot.prayer.isObligatory) onTogglePrayed else null) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DayloIconSquare(
                icon = if (isNext) DayloIcons.Prayer else DayloIcons.Clock,
                color = if (isNext) DayloSection.Prayer.color else Daylo.colors.surfaceAlt,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayloText(name, style = Daylo.type.heading, maxLines = 1)
                    if (isNext) {
                        DayloChip(stringResource(Res.string.prayer_next_label), DayloSection.Prayer.color)
                    }
                }
                DayloText(
                    text = dayloTimeText(slot.time.hour, slot.time.minute) + " · " + stringResource(mode.labelRes()),
                    style = Daylo.type.caption,
                    color = if (mode == PrayerAlertMode.AlarmBypassSilent) Daylo.colors.text else Daylo.colors.textMuted,
                    maxLines = 1,
                )
            }
            if (slot.prayer.isObligatory) {
                DayloChoiceChip(
                    text = stringResource(if (slot.prayed) Res.string.prayer_prayed_done else Res.string.prayer_mark_prayed),
                    selected = slot.prayed,
                    onClick = onTogglePrayed,
                    color = DayloPalette.Green,
                    showDot = false,
                )
            }
            DayloIconButton(
                icon = DayloIcons.Alarm,
                contentDescription = cycleCd,
                onClick = onCycleAlert,
                color = when (mode) {
                    PrayerAlertMode.AlarmBypassSilent -> DayloSection.Prayer.color
                    PrayerAlertMode.Normal -> Daylo.colors.surfaceAlt
                    PrayerAlertMode.Off -> Daylo.colors.background
                },
                modifier = Modifier.semantics { contentDescription = cycleCd },
            )
        }
    }
}
