package app.daylo.feature.prayer.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AsrMethod
import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.usecase.SetPreReminderMinutesUseCase
import app.daylo.feature.prayer.presentation.labelRes
import app.daylo.feature.prayer.presentation.resources.Res
import app.daylo.feature.prayer.presentation.resources.prayer_action_stop
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_adjust
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_level
import app.daylo.feature.prayer.presentation.resources.prayer_alarm_volume_muted_body
import app.daylo.feature.prayer.presentation.resources.prayer_asr_hanafi
import app.daylo.feature.prayer.presentation.resources.prayer_asr_standard
import app.daylo.feature.prayer.presentation.resources.prayer_city_search
import app.daylo.feature.prayer.presentation.resources.prayer_city_toast
import app.daylo.feature.prayer.presentation.resources.prayer_method_egyptian
import app.daylo.feature.prayer.presentation.resources.prayer_method_isna
import app.daylo.feature.prayer.presentation.resources.prayer_method_karachi
import app.daylo.feature.prayer.presentation.resources.prayer_method_mwl
import app.daylo.feature.prayer.presentation.resources.prayer_method_umm_al_qura
import app.daylo.feature.prayer.presentation.resources.prayer_offset_decrease
import app.daylo.feature.prayer.presentation.resources.prayer_offset_increase
import app.daylo.feature.prayer.presentation.resources.prayer_offset_minus
import app.daylo.feature.prayer.presentation.resources.prayer_offset_none
import app.daylo.feature.prayer.presentation.resources.prayer_offset_plus
import app.daylo.feature.prayer.presentation.resources.prayer_pre_minutes
import app.daylo.feature.prayer.presentation.resources.prayer_pre_off
import app.daylo.feature.prayer.presentation.resources.prayer_settings_alerts_section
import app.daylo.feature.prayer.presentation.resources.prayer_settings_asr_section
import app.daylo.feature.prayer.presentation.resources.prayer_settings_audio_section
import app.daylo.feature.prayer.presentation.resources.prayer_settings_city_section
import app.daylo.feature.prayer.presentation.resources.prayer_settings_method_section
import app.daylo.feature.prayer.presentation.resources.prayer_settings_pre_section
import app.daylo.feature.prayer.presentation.resources.prayer_settings_sound_section
import app.daylo.feature.prayer.presentation.resources.prayer_settings_title
import app.daylo.feature.prayer.presentation.resources.prayer_silent_ready_note
import app.daylo.feature.prayer.presentation.resources.prayer_sound_system
import app.daylo.feature.prayer.presentation.resources.prayer_sound_takbeer
import app.daylo.feature.prayer.presentation.resources.prayer_stop_takbeer
import app.daylo.feature.prayer.presentation.resources.prayer_test_body
import app.daylo.feature.prayer.presentation.resources.prayer_test_started
import app.daylo.feature.prayer.presentation.resources.prayer_test_takbeer
import app.daylo.feature.prayer.presentation.resources.prayer_test_title
import app.daylo.feature.prayer.presentation.titleRes
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PrayerSettingsRoute(
    onBack: () -> Unit,
    viewModel: PrayerSettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    val language = LocalAppLocale.current
    val isArabic = language.lowercase().startsWith("ar")
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(PrayerSettingsIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PrayerSettingsEffect.Back -> onBack()
            is PrayerSettingsEffect.CitySelected -> {
                val name = if (isArabic) effect.nameAr else effect.nameEn
                toast.show(getString(Res.string.prayer_city_toast, name))
            }
            PrayerSettingsEffect.TestAlertStarted -> toast.show(getString(Res.string.prayer_test_started))
        }
    }
    PrayerSettingsScreen(state, viewModel::onIntent)
}

@Composable
fun PrayerSettingsScreen(
    state: PrayerSettingsState,
    onIntent: (PrayerSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = LocalDayloNumbers.current
    val language = LocalAppLocale.current
    val isArabic = language.lowercase().startsWith("ar")
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val queryField = rememberTextFieldState(state.cityQuery)
    LaunchedEffect(queryField) {
        snapshotFlow { queryField.text.toString() }.collect { onIntent(PrayerSettingsIntent.CityQuery(it)) }
    }

    val testTitle = stringResource(Res.string.prayer_test_title)
    val testBody = stringResource(Res.string.prayer_test_body)
    val stopLabel = stringResource(Res.string.prayer_action_stop)

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = top + 8.dp,
            bottom = maxOf(keyboard, LocalTabBarInset.current) + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(stringResource(Res.string.prayer_settings_title), onBack = { onIntent(PrayerSettingsIntent.Back) })
        }

        item { DayloSectionLabel(stringResource(Res.string.prayer_settings_audio_section)) }
        item {
            DayloCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val alarmStatus = state.alarmStatus
                    val volPercent = alarmStatus?.alarmVolumePercent ?: 100
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        DayloIconSquare(
                            icon = DayloIcons.Alarm,
                            color = if (volPercent == 0) DayloPalette.Yellow else DayloSection.Prayer.color,
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            DayloText(
                                text = stringResource(Res.string.prayer_alarm_volume_level, numbers(volPercent.toLong())),
                                style = Daylo.type.heading,
                            )
                            val sub = when {
                                volPercent == 0 -> stringResource(Res.string.prayer_alarm_volume_muted_body)
                                alarmStatus?.isRingerSilent == true -> stringResource(Res.string.prayer_silent_ready_note, numbers(volPercent.toLong()))
                                else -> null
                            }
                            if (sub != null) {
                                DayloText(sub, style = Daylo.type.caption, color = Daylo.colors.textMuted)
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DayloPillButton(
                            text = stringResource(Res.string.prayer_alarm_volume_adjust),
                            onClick = { onIntent(PrayerSettingsIntent.OpenAlarmVolume) },
                            color = Daylo.colors.surfaceAlt,
                            compact = true,
                        )
                        DayloPillButton(
                            text = stringResource(
                                if (state.testingAlert) Res.string.prayer_stop_takbeer else Res.string.prayer_test_takbeer,
                            ),
                            onClick = {
                                if (state.testingAlert) {
                                    onIntent(PrayerSettingsIntent.StopAlert)
                                } else {
                                    onIntent(PrayerSettingsIntent.TestTakbeer(testTitle, testBody, stopLabel))
                                }
                            },
                            color = if (state.testingAlert) DayloPalette.Coral else DayloSection.Prayer.color,
                            compact = true,
                        )
                    }
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.prayer_settings_sound_section)) }
        item {
            DayloSegments(
                options = PrayerSoundChoice.entries,
                selected = state.settings.sound,
                onSelect = { onIntent(PrayerSettingsIntent.SelectSound(it)) },
                label = { choice ->
                    stringResource(
                        when (choice) {
                            PrayerSoundChoice.Takbeer -> Res.string.prayer_sound_takbeer
                            PrayerSoundChoice.SystemAlarm -> Res.string.prayer_sound_system
                        },
                    )
                },
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.prayer_settings_pre_section)) }
        item {
            DayloSegments(
                options = SetPreReminderMinutesUseCase.ALLOWED_PRE_MINUTES,
                selected = state.settings.preReminderMinutes,
                onSelect = { onIntent(PrayerSettingsIntent.SelectPreReminder(it)) },
                label = { minutes ->
                    if (minutes == 0) {
                        stringResource(Res.string.prayer_pre_off)
                    } else {
                        stringResource(Res.string.prayer_pre_minutes, numbers(minutes.toLong()))
                    }
                },
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.prayer_settings_alerts_section)) }
        items(PrayerName.entries, key = { it.name }) { prayer ->
            val offset = state.settings.offsetFor(prayer)
            val offsetLabel = when {
                offset > 0 -> stringResource(Res.string.prayer_offset_plus, numbers(offset.toLong()))
                offset < 0 -> stringResource(Res.string.prayer_offset_minus, numbers((-offset).toLong()))
                else -> stringResource(Res.string.prayer_offset_none)
            }
            DayloCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        DayloText(stringResource(prayer.titleRes()), style = Daylo.type.heading, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DayloIconButton(
                                icon = DayloIcons.Minus,
                                contentDescription = stringResource(Res.string.prayer_offset_decrease),
                                onClick = { onIntent(PrayerSettingsIntent.AdjustOffset(prayer, -1)) },
                                color = Daylo.colors.surfaceAlt,
                            )
                            DayloText(offsetLabel, style = Daylo.type.label, color = Daylo.colors.textMuted)
                            DayloIconButton(
                                icon = DayloIcons.Plus,
                                contentDescription = stringResource(Res.string.prayer_offset_increase),
                                onClick = { onIntent(PrayerSettingsIntent.AdjustOffset(prayer, +1)) },
                                color = Daylo.colors.surfaceAlt,
                            )
                        }
                    }
                    DayloSegments(
                        options = PrayerAlertMode.entries,
                        selected = state.settings.alertModeFor(prayer),
                        onSelect = { onIntent(PrayerSettingsIntent.SelectAlertMode(prayer, it)) },
                        label = { stringResource(it.labelRes(short = true)) },
                    )
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.prayer_settings_method_section)) }
        item {
            DayloSegments(
                options = CalculationMethod.entries,
                selected = state.settings.method,
                onSelect = { onIntent(PrayerSettingsIntent.SelectMethod(it)) },
                label = { method ->
                    stringResource(
                        when (method) {
                            CalculationMethod.Egyptian -> Res.string.prayer_method_egyptian
                            CalculationMethod.UmmAlQura -> Res.string.prayer_method_umm_al_qura
                            CalculationMethod.MuslimWorldLeague -> Res.string.prayer_method_mwl
                            CalculationMethod.ISNA -> Res.string.prayer_method_isna
                            CalculationMethod.Karachi -> Res.string.prayer_method_karachi
                        },
                    )
                },
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.prayer_settings_asr_section)) }
        item {
            DayloSegments(
                options = AsrMethod.entries,
                selected = state.settings.asrMethod,
                onSelect = { onIntent(PrayerSettingsIntent.SelectAsrMethod(it)) },
                label = { asr ->
                    stringResource(
                        when (asr) {
                            AsrMethod.Standard -> Res.string.prayer_asr_standard
                            AsrMethod.Hanafi -> Res.string.prayer_asr_hanafi
                        },
                    )
                },
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.prayer_settings_city_section)) }
        item {
            DayloTextField(
                state = queryField,
                placeholder = stringResource(Res.string.prayer_city_search),
            )
        }
        items(state.filteredCities.take(15), key = { it.id }) { city ->
            val selected = city.id == state.settings.cityId
            DayloCard {
                DayloListRow(
                    title = if (isArabic) city.nameAr else city.nameEn,
                    subtitle = if (isArabic) city.countryAr else city.countryEn,
                    leading = {
                        DayloIconSquare(
                            icon = if (selected) DayloIcons.Check else DayloIcons.Prayer,
                            color = if (selected) DayloSection.Prayer.color else Daylo.colors.surfaceAlt,
                        )
                    },
                    onClick = { onIntent(PrayerSettingsIntent.SelectCity(city)) },
                )
            }
        }
    }
}
