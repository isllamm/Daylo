package app.daylo.feature.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.dayMonthYear
import app.daylo.feature.settings.presentation.resources.Res
import app.daylo.feature.settings.presentation.resources.settings_ai_not_set
import app.daylo.feature.settings.presentation.resources.settings_ai_off
import app.daylo.feature.settings.presentation.resources.settings_ai_on
import app.daylo.feature.settings.presentation.resources.settings_ai_section
import app.daylo.feature.settings.presentation.resources.settings_ai_title
import app.daylo.feature.settings.presentation.resources.settings_app_lock
import app.daylo.feature.settings.presentation.resources.settings_app_lock_hint
import app.daylo.feature.settings.presentation.resources.settings_app_lock_no_screen_lock
import app.daylo.feature.settings.presentation.resources.settings_app_lock_not_supported
import app.daylo.feature.settings.presentation.resources.settings_backup
import app.daylo.feature.settings.presentation.resources.settings_backup_last
import app.daylo.feature.settings.presentation.resources.settings_backup_never
import app.daylo.feature.settings.presentation.resources.settings_battery
import app.daylo.feature.settings.presentation.resources.settings_battery_ok
import app.daylo.feature.settings.presentation.resources.settings_battery_on
import app.daylo.feature.settings.presentation.resources.settings_data
import app.daylo.feature.settings.presentation.resources.settings_design_system
import app.daylo.feature.settings.presentation.resources.settings_design_system_hint
import app.daylo.feature.settings.presentation.resources.settings_developer
import app.daylo.feature.settings.presentation.resources.settings_language
import app.daylo.feature.settings.presentation.resources.settings_language_arabic
import app.daylo.feature.settings.presentation.resources.settings_language_english
import app.daylo.feature.settings.presentation.resources.settings_notifications
import app.daylo.feature.settings.presentation.resources.settings_notifications_off
import app.daylo.feature.settings.presentation.resources.settings_notifications_on
import app.daylo.feature.settings.presentation.resources.settings_privacy
import app.daylo.feature.settings.presentation.resources.settings_reminders
import app.daylo.feature.settings.presentation.resources.settings_system
import app.daylo.feature.settings.presentation.resources.settings_test_reminder
import app.daylo.feature.settings.presentation.resources.settings_test_reminder_hint
import app.daylo.feature.settings.presentation.resources.settings_test_reminder_sent
import app.daylo.feature.settings.presentation.resources.settings_theme
import app.daylo.feature.settings.presentation.resources.settings_theme_dark
import app.daylo.feature.settings.presentation.resources.settings_theme_light
import app.daylo.feature.settings.presentation.resources.settings_title
import app.daylo.feature.settings.presentation.resources.settings_turn_on
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** [showDeveloperTools] is true in debug builds; it adds a link to the design system gallery. */
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAiSettings: () -> Unit,
    showDeveloperTools: Boolean,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(SettingsIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.OpenGallery -> onOpenGallery()
            SettingsEffect.OpenBackup -> onOpenBackup()
            SettingsEffect.OpenAiSettings -> onOpenAiSettings()
            SettingsEffect.Back -> onBack()
            SettingsEffect.TestReminderSent -> toast.show(getString(Res.string.settings_test_reminder_sent))
            SettingsEffect.LockNeedsScreenLock -> toast.show(getString(Res.string.settings_app_lock_no_screen_lock))
            SettingsEffect.LockNotSupported -> toast.show(getString(Res.string.settings_app_lock_not_supported))
        }
    }
    SettingsScreen(state, showDeveloperTools, viewModel::onIntent)
}

@Composable
fun SettingsScreen(
    state: SettingsState,
    showDeveloperTools: Boolean,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { DayloTopBar(stringResource(Res.string.settings_title), onBack = { onIntent(SettingsIntent.Back) }) }

        item { DayloSectionLabel(stringResource(Res.string.settings_language)) }
        item {
            DayloSegments(
                options = AppLanguage.entries,
                selected = state.language,
                onSelect = { onIntent(SettingsIntent.ChangeLanguage(it)) },
                label = { it.label() },
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.settings_theme)) }
        item {
            DayloSegments(
                options = AppTheme.entries,
                selected = state.theme,
                onSelect = { onIntent(SettingsIntent.ChangeTheme(it)) },
                label = { it.label() },
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.settings_reminders)) }
        item { RemindersCard(state, onIntent) }

        item { DayloSectionLabel(stringResource(Res.string.settings_ai_section)) }
        item {
            val aiStatus = when {
                !state.aiConfigured -> stringResource(Res.string.settings_ai_not_set)
                state.aiEnabled -> stringResource(Res.string.settings_ai_on)
                else -> stringResource(Res.string.settings_ai_off)
            }
            DayloCard {
                DayloListRow(
                    title = stringResource(Res.string.settings_ai_title),
                    subtitle = aiStatus,
                    leading = { DayloIconSquare(DayloIcons.Sparkle, DayloPalette.Aqua) },
                    trailing = { DayloIcon(DayloIcons.Chevron, contentDescription = null, tint = Daylo.colors.textMuted) },
                    onClick = { onIntent(SettingsIntent.OpenAiSettings) },
                )
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.settings_privacy)) }
        item {
            DayloCard {
                DayloSwitchRow(
                    title = stringResource(Res.string.settings_app_lock),
                    subtitle = stringResource(Res.string.settings_app_lock_hint),
                    checked = state.appLockOn,
                    onCheckedChange = { if (!state.appLockBusy) onIntent(SettingsIntent.AppLock(it)) },
                    color = DayloPalette.Violet,
                )
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.settings_data)) }
        item {
            val last = state.lastBackup
            DayloCard {
                DayloListRow(
                    title = stringResource(Res.string.settings_backup),
                    subtitle = if (last == null) {
                        stringResource(Res.string.settings_backup_never)
                    } else {
                        stringResource(Res.string.settings_backup_last, DayloFormat.dayMonthYear(last, LocalAppLocale.current))
                    },
                    leading = { DayloIconSquare(DayloIcons.Lock, DayloPalette.Yellow) },
                    trailing = { DayloIcon(DayloIcons.Chevron, contentDescription = null, tint = Daylo.colors.textMuted) },
                    onClick = { onIntent(SettingsIntent.OpenBackup) },
                )
            }
        }

        if (showDeveloperTools) {
            item { DayloSectionLabel(stringResource(Res.string.settings_developer)) }
            item {
                DayloCard {
                    DayloListRow(
                        title = stringResource(Res.string.settings_design_system),
                        subtitle = stringResource(Res.string.settings_design_system_hint),
                        leading = { DayloIconSquare(DayloIcons.Grid, DayloPalette.Violet) },
                        trailing = { DayloIcon(DayloIcons.Chevron, contentDescription = null, tint = Daylo.colors.textMuted) },
                        onClick = { onIntent(SettingsIntent.OpenGallery) },
                    )
                }
            }
        }
    }
}

/** Language names are always written in their own language, so anyone can find theirs. */
@Composable
private fun AppLanguage.label(): String = when (this) {
    AppLanguage.System -> stringResource(Res.string.settings_system)
    AppLanguage.English -> stringResource(Res.string.settings_language_english)
    AppLanguage.Arabic -> stringResource(Res.string.settings_language_arabic)
}

@Composable
private fun AppTheme.label(): String = when (this) {
    AppTheme.System -> stringResource(Res.string.settings_system)
    AppTheme.Light -> stringResource(Res.string.settings_theme_light)
    AppTheme.Dark -> stringResource(Res.string.settings_theme_dark)
}

@Composable
private fun RemindersCard(state: SettingsState, onIntent: (SettingsIntent) -> Unit) {
    DayloCard {
        val allowed = state.notificationsAllowed
        DayloListRow(
            title = stringResource(Res.string.settings_notifications),
            subtitle = when (allowed) {
                true -> stringResource(Res.string.settings_notifications_on)
                false -> stringResource(Res.string.settings_notifications_off)
                null -> null
            },
            leading = { DayloIconSquare(DayloIcons.Clock, if (allowed == false) DayloPalette.Yellow else DayloPalette.Green) },
            trailing = {
                if (allowed == false) {
                    DayloPillButton(
                        text = stringResource(Res.string.settings_turn_on),
                        onClick = { onIntent(SettingsIntent.TurnOnNotifications) },
                        color = DayloPalette.Yellow,
                        compact = true,
                    )
                } else {
                    DayloIcon(DayloIcons.Chevron, contentDescription = null, tint = Daylo.colors.textMuted)
                }
            },
            onClick = if (allowed == false) null else ({ onIntent(SettingsIntent.OpenNotificationSettings) }),
        )
        if (state.batteryRowShown) {
            DayloListRow(
                title = stringResource(Res.string.settings_battery),
                subtitle = stringResource(if (state.batteryUnrestricted) Res.string.settings_battery_ok else Res.string.settings_battery_on),
                leading = { DayloIconSquare(DayloIcons.Health, if (state.batteryUnrestricted) DayloPalette.Green else DayloPalette.Yellow) },
                trailing = { DayloIcon(DayloIcons.Chevron, contentDescription = null, tint = Daylo.colors.textMuted) },
                onClick = { onIntent(SettingsIntent.OpenBatterySettings) },
                showDivider = true,
            )
        }
        DayloListRow(
            title = stringResource(Res.string.settings_test_reminder),
            subtitle = stringResource(Res.string.settings_test_reminder_hint),
            leading = { DayloIconSquare(DayloIcons.Pill, DayloPalette.Aqua) },
            onClick = { onIntent(SettingsIntent.SendTestReminder) },
            showDivider = true,
        )
    }
}
