package app.daylo.feature.today.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.Money
import app.daylo.core.common.settings.HomeModule
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloFoilStyle
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloProgressRing
import app.daylo.core.designsystem.component.DayloRollingNumber
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.DayloTypewriterText
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloBreathing
import app.daylo.core.designsystem.component.dayloConfetti
import app.daylo.core.designsystem.component.dayloDisintegrate
import app.daylo.core.designsystem.component.dayloFoil
import app.daylo.core.designsystem.component.dayloGlowBorder
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.dayloShockwave
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.designsystem.component.rememberDayloConfettiState
import app.daylo.core.designsystem.component.rememberDayloShockwaveState
import app.daylo.core.designsystem.component.rememberDayloTiltState
import app.daylo.core.designsystem.component.dayloTilt
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.designsystem.theme.rememberDayloHaptics
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.currencySymbol
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.expenses.api.PendingCaptureItem
import app.daylo.feature.expenses.api.SafeToSpendGlance
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.reading.api.ReadingDefaults
import app.daylo.feature.today.domain.rules.EquilibriumScore
import app.daylo.feature.today.domain.rules.Greeting
import app.daylo.feature.today.domain.rules.TimelineEntry
import app.daylo.feature.today.presentation.resources.Res
import app.daylo.feature.today.presentation.resources.today_add_water
import app.daylo.feature.today.presentation.resources.today_add_water_label
import app.daylo.feature.today.presentation.resources.today_assistant
import app.daylo.feature.today.presentation.resources.today_bill_due_in_days
import app.daylo.feature.today.presentation.resources.today_bill_due_today
import app.daylo.feature.today.presentation.resources.today_bill_due_tomorrow
import app.daylo.feature.today.presentation.resources.today_bill_overdue_days
import app.daylo.feature.today.presentation.resources.today_bill_paid
import app.daylo.feature.today.presentation.resources.today_capture_confirm
import app.daylo.feature.today.presentation.resources.today_capture_confirmed
import app.daylo.feature.today.presentation.resources.today_capture_ignore
import app.daylo.feature.today.presentation.resources.today_capture_label
import app.daylo.feature.today.presentation.resources.today_completed_earlier
import app.daylo.feature.today.presentation.resources.today_digest_focus
import app.daylo.feature.today.presentation.resources.today_digest_pace_good
import app.daylo.feature.today.presentation.resources.today_digest_pace_high
import app.daylo.feature.today.presentation.resources.today_digest_prayers
import app.daylo.feature.today.presentation.resources.today_digest_title
import app.daylo.feature.today.presentation.resources.today_dose_taken
import app.daylo.feature.today.presentation.resources.today_task_label
import app.daylo.feature.today.presentation.resources.today_wind_down_action
import app.daylo.feature.today.presentation.resources.today_wind_down_body
import app.daylo.feature.today.presentation.resources.today_wind_down_done
import app.daylo.feature.today.presentation.resources.today_wind_down_title
import app.daylo.feature.today.presentation.resources.today_equilibrium_hint
import app.daylo.feature.today.presentation.resources.today_flow_title
import app.daylo.feature.today.presentation.resources.today_greeting_afternoon
import app.daylo.feature.today.presentation.resources.today_greeting_evening
import app.daylo.feature.today.presentation.resources.today_greeting_morning
import app.daylo.feature.today.presentation.resources.today_greeting_night
import app.daylo.feature.today.presentation.resources.today_hide_completed
import app.daylo.feature.today.presentation.resources.today_mark_paid
import app.daylo.feature.today.presentation.resources.today_money
import app.daylo.feature.today.presentation.resources.today_notifications_off_body
import app.daylo.feature.today.presentation.resources.today_notifications_off_title
import app.daylo.feature.today.presentation.resources.today_prayer
import app.daylo.feature.today.presentation.resources.today_prayer_asr
import app.daylo.feature.today.presentation.resources.today_prayer_dhuhr
import app.daylo.feature.today.presentation.resources.today_prayer_fajr
import app.daylo.feature.today.presentation.resources.today_prayer_isha
import app.daylo.feature.today.presentation.resources.today_prayer_maghrib
import app.daylo.feature.today.presentation.resources.today_prayer_next
import app.daylo.feature.today.presentation.resources.today_prayer_progress
import app.daylo.feature.today.presentation.resources.today_prayer_sunrise
import app.daylo.feature.today.presentation.resources.today_reading_more
import app.daylo.feature.today.presentation.resources.today_reading_page
import app.daylo.feature.today.presentation.resources.today_reading_page_of
import app.daylo.feature.today.presentation.resources.today_safe_resets
import app.daylo.feature.today.presentation.resources.today_safe_today
import app.daylo.feature.today.presentation.resources.today_settings
import app.daylo.feature.today.presentation.resources.today_take
import app.daylo.feature.today.presentation.resources.today_turn_on
import app.daylo.feature.today.presentation.resources.today_vis_bills
import app.daylo.feature.today.presentation.resources.today_vis_meds
import app.daylo.feature.today.presentation.resources.today_vis_read
import app.daylo.feature.today.presentation.resources.today_water
import app.daylo.feature.today.presentation.resources.today_water_added
import app.daylo.feature.today.presentation.resources.today_water_progress
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val QUICK_WATER_ML = 250

/** Connects the ViewModel to the screen. Navigation is passed in, so this feature knows no other feature. */
@Composable
fun TodayRoute(
    onOpenAssistant: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrayer: () -> Unit,
    onOpenMedicine: () -> Unit,
    onAddMedicine: () -> Unit,
    onOpenWater: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenReading: () -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    val numbers = LocalDayloNumbers.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(TodayIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            TodayEffect.OpenAssistant -> onOpenAssistant()
            TodayEffect.OpenSettings -> onOpenSettings()
            TodayEffect.OpenPrayer -> onOpenPrayer()
            TodayEffect.OpenMedicine -> onOpenMedicine()
            TodayEffect.AddMedicine -> onAddMedicine()
            TodayEffect.OpenWater -> onOpenWater()
            is TodayEffect.DoseTaken -> toast.show(getString(Res.string.today_dose_taken, effect.name))
            is TodayEffect.WaterAdded -> toast.show(getString(Res.string.today_water_added, numbers(effect.amountMl.toLong())))
            TodayEffect.OpenExpenses -> onOpenExpenses()
            TodayEffect.OpenBills -> onOpenBills()
            TodayEffect.BillPaid -> toast.show(getString(Res.string.today_bill_paid))
            TodayEffect.OpenReading -> onOpenReading()
            TodayEffect.CaptureConfirmed -> toast.show(getString(Res.string.today_capture_confirmed))
            TodayEffect.TasksMovedToTomorrow -> toast.show(getString(Res.string.today_wind_down_done))
        }
    }
    TodayScreen(state, viewModel::onIntent)
}

@Composable
fun TodayScreen(
    state: TodayState,
    onIntent: (TodayIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val isArabic = language.lowercase().startsWith("ar")
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val today = state.date
    val confetti = rememberDayloConfettiState()
    val eqPercent = state.equilibrium?.percent ?: 0
    var lastPercent by remember { mutableIntStateOf(eqPercent) }
    LaunchedEffect(eqPercent) {
        if (eqPercent == 100 && lastPercent in 1..99) confetti.celebrate()
        lastPercent = eqPercent
    }

    Box(modifier.fillMaxSize().dayloConfetti(confetti)) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        state.date?.let {
                            DayloText(DayloFormat.longDate(it, language), style = Daylo.type.label, color = Daylo.colors.textMuted)
                        }
                        DayloTypewriterText(
                            text = stringResource(state.greeting.text()),
                            style = Daylo.type.title,
                            color = Daylo.colors.text,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayloIconButton(
                            icon = DayloIcons.Sparkle,
                            contentDescription = stringResource(Res.string.today_assistant),
                            onClick = { onIntent(TodayIntent.OpenAssistant) },
                        )
                        DayloIconButton(
                            icon = DayloIcons.Settings,
                            contentDescription = stringResource(Res.string.today_settings),
                            onClick = { onIntent(TodayIntent.OpenSettings) },
                        )
                    }
                }
                state.hijriDate?.let { hijri ->
                    DayloText(
                        text = if (isArabic) hijri.formatAr(numbers) else hijri.formatEn(),
                        style = Daylo.type.caption,
                        color = Daylo.colors.sage,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                }
            }
        }

        if (state.notificationsOff && state.medicine?.hasMedicines == true) {
            item { NotificationsOffCard(onTurnOn = { onIntent(TodayIntent.TurnOnNotifications) }) }
        }

        // Hero Prayer + Equilibrium Arc
        state.prayer?.let { prayer ->
            item {
                HeroAnchorCard(
                    prayer = prayer,
                    equilibrium = state.equilibrium,
                    onOpen = { onIntent(TodayIntent.OpenPrayer) },
                )
            }
        }

        // 2-column Bento glance row (Safe Today + Hydration)
        item {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MoneyBentoCard(
                    safe = state.safeToSpend,
                    monthSpend = state.monthSpend,
                    onOpen = { onIntent(TodayIntent.OpenExpenses) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                if (HomeModule.Water !in state.hiddenModules) {
                    state.water?.let { water ->
                        WaterBentoCard(
                            totalMl = water.totalMl,
                            goalMl = water.goalMl,
                            onOpen = { onIntent(TodayIntent.OpenWater) },
                            onAdd = { onIntent(TodayIntent.AddWater(QUICK_WATER_ML)) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }

        // Offline auto-captured Egyptian bank / InstaPay alert banner
        val topCapture = state.pendingCaptures.firstOrNull()
        if (topCapture != null) {
            item { CaptureBannerCard(topCapture, onIntent) }
        }

        // Quiet Evening Wind-Down card (after 8 PM with unfinished priorities)
        if (state.showWindDown) {
            item {
                WindDownCard(
                    count = state.unfinishedTasksCount,
                    onMove = { onIntent(TodayIntent.CarryOverTasksToTomorrow) },
                )
            }
        }

        // Weekly Rhythm Digest (shown Fri/Sat or whenever focus sessions exist this week)
        val isWeekend = today?.dayOfWeek == DayOfWeek.FRIDAY || today?.dayOfWeek == DayOfWeek.SATURDAY
        if (isWeekend || state.weeklyFocusMinutes > 0) {
            item {
                WeeklyDigestCard(
                    focusMinutes = state.weeklyFocusMinutes,
                    prayer = state.prayer,
                    safe = state.safeToSpend,
                )
            }
        }

        // Today's Flow (Prayer-Anchored Living Timeline)
        if (today != null && state.timeline.isNotEmpty()) {
            item {
                TimelineHeader(
                    hiddenModules = state.hiddenModules,
                    onToggle = { onIntent(TodayIntent.ToggleModuleVisibility(it)) },
                )
            }
            val (completed, active) = state.timeline.partition { it.completed }
            item {
                Column {
                    if (completed.isNotEmpty()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(DayloShapes.chip)
                                .clickable { onIntent(TodayIntent.ToggleCompletedEarlier) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DayloText(
                                text = if (state.showCompletedEarlier) {
                                    stringResource(Res.string.today_hide_completed)
                                } else {
                                    stringResource(Res.string.today_completed_earlier, numbers(completed.size.toLong()))
                                },
                                style = Daylo.type.caption,
                                color = Daylo.colors.textMuted,
                            )
                            DayloIcon(
                                if (state.showCompletedEarlier) DayloIcons.Minus else DayloIcons.Chevron,
                                contentDescription = null,
                                size = 16.dp,
                                tint = Daylo.colors.textMuted,
                            )
                        }
                        if (state.showCompletedEarlier) {
                            completed.forEachIndexed { idx, entry ->
                                TimelineRow(
                                    entry = entry,
                                    today = today,
                                    isLast = active.isEmpty() && idx == completed.lastIndex,
                                    state = state,
                                    onIntent = onIntent,
                                )
                            }
                        }
                    }
                    active.forEachIndexed { idx, entry ->
                        TimelineRow(
                            entry = entry,
                            today = today,
                            isLast = idx == active.lastIndex,
                            state = state,
                            onIntent = onIntent,
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun HeroAnchorCard(
    prayer: PrayerDaySummary,
    equilibrium: EquilibriumScore?,
    onOpen: () -> Unit,
) {
    val numbers = LocalDayloNumbers.current
    val language = LocalAppLocale.current
    val isArabic = language.lowercase().startsWith("ar")
    val city = if (isArabic) prayer.cityNameAr else prayer.cityNameEn
    val accent = DayloSection.Prayer.accent()
    val tilt = rememberDayloTiltState()
    val perfect = equilibrium?.percent == 100
    DayloTile(
        color = accent,
        onClick = onOpen,
        modifier = Modifier
            .dayloGlowBorder(
                shape = DayloShapes.tile,
                colors = listOf(accent, Daylo.colors.amber, accent),
                enabled = perfect,
            )
            .dayloTilt(tilt, subtle = true)
            .dayloFoil(tilt, style = DayloFoilStyle.Prism, intensity = if (perfect) 0.40f else 0.20f, enabled = true),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DayloText(
                    stringResource(Res.string.today_prayer) + " · " + city,
                    style = Daylo.type.label,
                    color = Daylo.colors.textMuted,
                    maxLines = 1,
                )
                val next = prayer.next
                if (next != null) {
                    val nextName = stringResource(next.prayer.todayLabelRes())
                    DayloText(
                        text = stringResource(Res.string.today_prayer_next, nextName, dayloTimeText(next.time.hour, next.time.minute)),
                        style = Daylo.type.title.merge(fontSize = 22.sp, lineHeight = 28.sp),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 22.sp, stepSize = 0.5.sp),
                    )
                }
                DayloText(
                    text = stringResource(
                        Res.string.today_prayer_progress,
                        numbers(prayer.prayedCount.toLong()),
                        numbers(prayer.obligatoryCount.toLong()),
                    ) + " · " + stringResource(Res.string.today_equilibrium_hint),
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                )
            }
            if (equilibrium != null) {
                DayloProgressRing(
                    progress = equilibrium.percent / 100f,
                    color = accent,
                    size = 64.dp,
                    stroke = 6.dp,
                ) {
                    DayloRollingNumber(
                        value = equilibrium.percent.toLong(),
                        style = Daylo.type.label,
                        color = accent,
                        format = { "${numbers(it)}%" },
                    )
                }
            }
        }
    }
}

@Composable
private fun MoneyBentoCard(
    safe: SafeToSpendGlance?,
    monthSpend: Money?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = LocalDayloNumbers.current
    val symbol = currencySymbol()
    val accent = if (safe != null && !safe.onTrack) Daylo.colors.rose else Daylo.colors.amber
    val tilt = rememberDayloTiltState()
    DayloTile(
        color = accent,
        onClick = onOpen,
        modifier = modifier.dayloTilt(tilt, subtle = true),
    ) {
        Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (safe != null) {
                DayloText(stringResource(Res.string.today_safe_today), style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1)
                DayloRollingNumber(
                    value = safe.safeToday.piasters / 100L,
                    style = Daylo.type.title.merge(fontSize = 24.sp, lineHeight = 30.sp),
                    color = accent,
                    format = { "${numbers(it)} $symbol" },
                )
                Spacer(Modifier.weight(1f))
                DayloText(
                    stringResource(Res.string.today_safe_resets, numbers(safe.cycleStartDay.toLong())),
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                    maxLines = 1,
                )
            } else {
                DayloText(stringResource(Res.string.today_money), style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1)
                DayloText(
                    monthSpend?.let { moneyTextShort(it) } ?: "–",
                    style = Daylo.type.title.merge(fontSize = 24.sp, lineHeight = 30.sp),
                    color = accent,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 24.sp, stepSize = 0.5.sp),
                )
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WaterBentoCard(
    totalMl: Int,
    goalMl: Int,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = LocalDayloNumbers.current
    val haptics = rememberDayloHaptics()
    val accent = DayloSection.Water.accent()
    val tilt = rememberDayloTiltState()
    val wave = rememberDayloShockwaveState()
    DayloTile(
        color = accent,
        onClick = onOpen,
        modifier = modifier
            .dayloShockwave(wave)
            .dayloTilt(tilt, subtle = true),
    ) {
        Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DayloText(stringResource(Res.string.today_water), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                val label = stringResource(Res.string.today_add_water_label, numbers(QUICK_WATER_ML.toLong()))
                Box(
                    Modifier
                        .dayloPop(trigger = totalMl > 0 && totalMl >= goalMl, colors = listOf(accent, Daylo.colors.sage))
                        .clip(DayloShapes.pill)
                        .background(accent.copy(alpha = 0.16f))
                        .clickable(role = Role.Button) {
                            haptics.confirm()
                            wave.trigger()
                            onAdd()
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                        .semantics { contentDescription = label },
                ) {
                    DayloText(
                        text = stringResource(Res.string.today_add_water, numbers(QUICK_WATER_ML.toLong())),
                        style = Daylo.type.caption,
                        color = accent,
                        maxLines = 1,
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                DayloRollingNumber(
                    value = totalMl.toLong(),
                    style = Daylo.type.heading.merge(fontSize = 18.sp),
                    color = Daylo.colors.text,
                    format = { numbers(it) },
                )
                DayloText(
                    text = "/ ${numbers(goalMl.toLong())}",
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.weight(1f))
            DayloProgressBar(
                progress = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl).coerceIn(0f, 1f),
                color = accent,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun CaptureBannerCard(item: PendingCaptureItem, onIntent: (TodayIntent) -> Unit) {
    val accent = Daylo.colors.amber
    val colors = Daylo.colors
    val dissolve = remember(item.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier
            .fillMaxWidth()
            .dayloDisintegrate { dissolve.value }
            .clip(DayloShapes.card)
            .background(accent.copy(alpha = if (colors.isDark) 0.15f else 0.10f))
            .border(1.dp, accent.copy(alpha = 0.35f), DayloShapes.card)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayloText(
            text = stringResource(Res.string.today_capture_label, item.provider),
            style = Daylo.type.caption,
            color = accent,
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DayloText(item.merchant, style = Daylo.type.heading, maxLines = 1, modifier = Modifier.weight(1f))
            DayloText(moneyTextShort(item.amount), style = Daylo.type.heading, color = accent, maxLines = 1)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DayloPillButton(
                text = stringResource(Res.string.today_capture_ignore),
                onClick = {
                    scope.launch {
                        dissolve.animateTo(1f, tween(550))
                        onIntent(TodayIntent.DismissCapture(item.id))
                    }
                },
                color = colors.surfaceAlt,
                compact = true,
                modifier = Modifier.weight(1f),
            )
            DayloPillButton(
                text = stringResource(Res.string.today_capture_confirm),
                onClick = { onIntent(TodayIntent.ConfirmCapture(item.id)) },
                color = accent,
                compact = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TimelineHeader(
    hiddenModules: Set<HomeModule>,
    onToggle: (HomeModule) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayloText(stringResource(Res.string.today_flow_title), style = Daylo.type.label, color = Daylo.colors.textMuted)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VisibilityChip(stringResource(Res.string.today_vis_meds), active = HomeModule.Medicine !in hiddenModules) { onToggle(HomeModule.Medicine) }
            VisibilityChip(stringResource(Res.string.today_vis_bills), active = HomeModule.Bills !in hiddenModules) { onToggle(HomeModule.Bills) }
            VisibilityChip(stringResource(Res.string.today_vis_read), active = HomeModule.Reading !in hiddenModules) { onToggle(HomeModule.Reading) }
        }
    }
}

@Composable
private fun VisibilityChip(label: String, active: Boolean, onClick: () -> Unit) {
    val accent = Daylo.colors.sage
    Box(
        Modifier
            .clip(DayloShapes.pill)
            .background(if (active) accent.copy(alpha = 0.14f) else Daylo.colors.surface)
            .border(1.dp, if (active) accent.copy(alpha = 0.40f) else Daylo.colors.line, DayloShapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        DayloText(label, style = Daylo.type.caption, color = if (active) accent else Daylo.colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun TimelineRow(
    entry: TimelineEntry,
    today: LocalDate,
    isLast: Boolean,
    state: TodayState,
    onIntent: (TodayIntent) -> Unit,
) {
    val haptics = rememberDayloHaptics()
    val numbers = LocalDayloNumbers.current
    val (dotColor, timeText) = when (entry) {
        is TimelineEntry.PrayerSlot -> DayloSection.Prayer.accent() to dayloTimeText(entry.time.hour, entry.time.minute)
        is TimelineEntry.DoseSlot -> DayloSection.Medicine.accent() to dayloTimeText(entry.time.hour, entry.time.minute)
        is TimelineEntry.BillSlot -> DayloSection.Bills.accent() to dueText(today, entry.dueDate)
        is TimelineEntry.ReadingSlot -> DayloSection.Reading.accent() to dayloTimeText(21, 30)
        is TimelineEntry.TaskSlot -> Daylo.colors.iris to dayloTimeText(entry.sortMinute / 60, entry.sortMinute % 60)
    }
    val highlight = entry is TimelineEntry.PrayerSlot && entry.isNext

    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .alpha(if (entry.completed) 0.65f else 1f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayloText(
            text = timeText,
            style = Daylo.type.caption,
            color = Daylo.colors.textMuted,
            maxLines = 1,
            modifier = Modifier.width(56.dp).padding(top = 14.dp),
        )
        Column(
            Modifier.width(14.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .padding(top = 16.dp)
                    .size(if (highlight) 12.dp else 10.dp)
                    .dayloBreathing(enabled = highlight)
                    .clip(CircleShape)
                    .background(if (entry.completed || highlight) dotColor else Color.Transparent)
                    .border(2.dp, dotColor, CircleShape),
            )
            if (!isLast) {
                Box(Modifier.width(1.5.dp).weight(1f).padding(top = 4.dp).background(Daylo.colors.line))
            }
        }
        val bg = if (highlight) dotColor.copy(alpha = if (Daylo.colors.isDark) 0.16f else 0.10f) else Daylo.colors.surface
        val border = if (highlight) dotColor.copy(alpha = 0.35f) else Daylo.colors.line
        Row(
            Modifier
                .weight(1f)
                .padding(bottom = 8.dp)
                .clip(DayloShapes.input)
                .background(bg)
                .border(1.dp, border, DayloShapes.input)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (entry) {
                is TimelineEntry.PrayerSlot -> {
                    Column(Modifier.weight(1f)) {
                        DayloText(stringResource(entry.prayer.todayLabelRes()), style = Daylo.type.heading, maxLines = 1)
                        if (entry.isNext) {
                            DayloChip(stringResource(Res.string.today_prayer), dotColor)
                        }
                    }
                    Box(
                        Modifier
                            .size(28.dp)
                            .dayloPop(entry.prayed, listOf(dotColor, Daylo.colors.amber))
                            .clip(CircleShape)
                            .background(if (entry.prayed) dotColor else Color.Transparent)
                            .border(1.5.dp, if (entry.prayed) dotColor else Daylo.colors.textMuted, CircleShape)
                            .clickable {
                                haptics.confirm()
                                onIntent(TodayIntent.TogglePrayer(entry.prayer, !entry.prayed))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (entry.prayed) DayloIcon(DayloIcons.Check, contentDescription = null, tint = DayloPalette.White, size = 16.dp)
                    }
                }
                is TimelineEntry.DoseSlot -> {
                    Column(Modifier.weight(1f)) {
                        DayloText(entry.name, style = Daylo.type.heading, maxLines = 1)
                        if (entry.dose.isNotBlank()) DayloText(entry.dose, style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1)
                    }
                    if (!entry.completed) {
                        DayloPillButton(
                            text = stringResource(Res.string.today_take),
                            onClick = {
                                haptics.confirm()
                                onIntent(TodayIntent.TakeDose(entry.medicineId, entry.time))
                            },
                            color = dotColor,
                            compact = true,
                        )
                    } else {
                        DayloIcon(DayloIcons.Check, contentDescription = null, tint = dotColor, size = 18.dp)
                    }
                }
                is TimelineEntry.BillSlot -> {
                    Column(Modifier.weight(1f)) {
                        DayloText(entry.name, style = Daylo.type.heading, maxLines = 1)
                        DayloText(moneyTextShort(entry.amount), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                    }
                    DayloPillButton(
                        text = stringResource(Res.string.today_mark_paid),
                        onClick = {
                            haptics.confirm()
                            onIntent(TodayIntent.PayBill(entry.billId))
                        },
                        enabled = entry.billId !in state.payingBills,
                        color = dotColor,
                        compact = true,
                    )
                }
                is TimelineEntry.ReadingSlot -> {
                    val totalPages = entry.totalPages
                    val page = if (totalPages == null) {
                        stringResource(Res.string.today_reading_page, numbers(entry.currentPage.toLong()))
                    } else {
                        stringResource(Res.string.today_reading_page_of, numbers(entry.currentPage.toLong()), numbers(totalPages.toLong()))
                    }
                    Column(Modifier.weight(1f)) {
                        DayloText(entry.title, style = Daylo.type.heading, maxLines = 1)
                        DayloText(page, style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1)
                    }
                    if (!entry.completed) {
                        val pages = numbers(ReadingDefaults.QUICK_PAGES.toLong())
                        DayloPillButton(
                            text = stringResource(Res.string.today_reading_more, pages),
                            onClick = {
                                haptics.confirm()
                                onIntent(TodayIntent.ReadPages(entry.bookId))
                            },
                            enabled = !state.readingBusy,
                            color = dotColor,
                            compact = true,
                        )
                    }
                }
                is TimelineEntry.TaskSlot -> {
                    Column(Modifier.weight(1f)) {
                        DayloText(entry.title, style = Daylo.type.heading, maxLines = 1)
                        val subtitle = entry.anchorPrayer ?: stringResource(Res.string.today_task_label)
                        DayloText(subtitle, style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1)
                    }
                    Box(
                        Modifier
                            .size(28.dp)
                            .dayloPop(entry.done, listOf(dotColor, Daylo.colors.sage))
                            .clip(CircleShape)
                            .background(if (entry.done) dotColor else Color.Transparent)
                            .border(1.5.dp, if (entry.done) dotColor else Daylo.colors.textMuted, CircleShape)
                            .clickable {
                                haptics.confirm()
                                onIntent(TodayIntent.ToggleTask(entry.taskId, !entry.done))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (entry.done) DayloIcon(DayloIcons.Check, contentDescription = null, tint = DayloPalette.White, size = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun WindDownCard(
    count: Int,
    onMove: () -> Unit,
) {
    val numbers = LocalDayloNumbers.current
    val haptics = rememberDayloHaptics()
    DayloTile(color = Daylo.colors.iris) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DayloText(stringResource(Res.string.today_wind_down_title), style = Daylo.type.heading)
            DayloText(
                stringResource(Res.string.today_wind_down_body, numbers(count.toLong())),
                style = Daylo.type.caption,
                color = Daylo.colors.textMuted,
            )
            DayloPillButton(
                text = stringResource(Res.string.today_wind_down_action),
                onClick = {
                    haptics.confirm()
                    onMove()
                },
                color = Daylo.colors.iris,
                compact = true,
            )
        }
    }
}

@Composable
private fun WeeklyDigestCard(
    focusMinutes: Int,
    prayer: PrayerDaySummary?,
    safe: SafeToSpendGlance?,
) {
    val numbers = LocalDayloNumbers.current
    DayloCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DayloText(stringResource(Res.string.today_digest_title), style = Daylo.type.label, color = Daylo.colors.textMuted)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DayloChip(
                    text = stringResource(Res.string.today_digest_focus, numbers(focusMinutes.toLong())),
                    color = Daylo.colors.iris,
                )
                if (prayer != null) {
                    DayloChip(
                        text = stringResource(
                            Res.string.today_digest_prayers,
                            numbers(prayer.prayedCount.toLong()),
                            numbers(prayer.obligatoryCount.toLong()),
                        ),
                        color = Daylo.colors.sage,
                    )
                }
                if (safe != null) {
                    DayloChip(
                        text = stringResource(
                            if (safe.onTrack) Res.string.today_digest_pace_good else Res.string.today_digest_pace_high,
                        ),
                        color = if (safe.onTrack) Daylo.colors.sage else Daylo.colors.rose,
                    )
                }
            }
        }
    }
}

private fun PrayerName.todayLabelRes() = when (this) {
    PrayerName.Fajr -> Res.string.today_prayer_fajr
    PrayerName.Sunrise -> Res.string.today_prayer_sunrise
    PrayerName.Dhuhr -> Res.string.today_prayer_dhuhr
    PrayerName.Asr -> Res.string.today_prayer_asr
    PrayerName.Maghrib -> Res.string.today_prayer_maghrib
    PrayerName.Isha -> Res.string.today_prayer_isha
}

@Composable
private fun dueText(today: LocalDate, due: LocalDate): String {
    val numbers = LocalDayloNumbers.current
    val days = today.daysUntil(due)
    return when {
        days < 0 -> pluralStringResource(Res.plurals.today_bill_overdue_days, -days, numbers((-days).toLong()))
        days == 0 -> stringResource(Res.string.today_bill_due_today)
        days == 1 -> stringResource(Res.string.today_bill_due_tomorrow)
        else -> pluralStringResource(Res.plurals.today_bill_due_in_days, days, numbers(days.toLong()))
    }
}

@Composable
private fun NotificationsOffCard(onTurnOn: () -> Unit) {
    DayloCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DayloIconSquare(DayloIcons.Clock, Daylo.colors.amber)
            Column(Modifier.weight(1f)) {
                DayloText(stringResource(Res.string.today_notifications_off_title), style = Daylo.type.heading)
                DayloText(stringResource(Res.string.today_notifications_off_body), color = Daylo.colors.textMuted)
            }
        }
        DayloPillButton(
            text = stringResource(Res.string.today_turn_on),
            onClick = onTurnOn,
            color = Daylo.colors.amber,
            compact = true,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

private fun Greeting.text() = when (this) {
    Greeting.Morning -> Res.string.today_greeting_morning
    Greeting.Afternoon -> Res.string.today_greeting_afternoon
    Greeting.Evening -> Res.string.today_greeting_evening
    Greeting.Night -> Res.string.today_greeting_night
}
