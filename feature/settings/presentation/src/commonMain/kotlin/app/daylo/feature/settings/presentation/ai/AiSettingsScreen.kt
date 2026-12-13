package app.daylo.feature.settings.presentation.ai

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
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPasswordField
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.settings.domain.model.AiModelChoice
import app.daylo.feature.settings.domain.model.AiPrivacyScope
import app.daylo.feature.settings.domain.model.AiTestOutcome
import app.daylo.feature.settings.presentation.resources.Res
import app.daylo.feature.settings.presentation.resources.ai_settings_enable
import app.daylo.feature.settings.presentation.resources.ai_settings_enable_hint
import app.daylo.feature.settings.presentation.resources.ai_settings_intro
import app.daylo.feature.settings.presentation.resources.ai_settings_key_missing_hint
import app.daylo.feature.settings.presentation.resources.ai_settings_key_placeholder
import app.daylo.feature.settings.presentation.resources.ai_settings_key_saved_hint
import app.daylo.feature.settings.presentation.resources.ai_settings_key_section
import app.daylo.feature.settings.presentation.resources.ai_settings_model_hint
import app.daylo.feature.settings.presentation.resources.ai_settings_model_hydrogen
import app.daylo.feature.settings.presentation.resources.ai_settings_model_lite
import app.daylo.feature.settings.presentation.resources.ai_settings_model_section
import app.daylo.feature.settings.presentation.resources.ai_settings_privacy_note
import app.daylo.feature.settings.presentation.resources.ai_settings_remove_key
import app.daylo.feature.settings.presentation.resources.ai_settings_save_key
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_bills
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_expenses
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_hint
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_medicine
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_notes
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_reading
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_savings
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_water
import app.daylo.feature.settings.presentation.resources.ai_settings_scope_workout
import app.daylo.feature.settings.presentation.resources.ai_settings_scopes_section
import app.daylo.feature.settings.presentation.resources.ai_settings_test
import app.daylo.feature.settings.presentation.resources.ai_settings_test_connected
import app.daylo.feature.settings.presentation.resources.ai_settings_test_failed
import app.daylo.feature.settings.presentation.resources.ai_settings_test_invalid
import app.daylo.feature.settings.presentation.resources.ai_settings_test_missing
import app.daylo.feature.settings.presentation.resources.ai_settings_test_offline
import app.daylo.feature.settings.presentation.resources.ai_settings_test_rate_limited
import app.daylo.feature.settings.presentation.resources.ai_settings_test_timeout
import app.daylo.feature.settings.presentation.resources.ai_settings_testing
import app.daylo.feature.settings.presentation.resources.ai_settings_title
import app.daylo.feature.settings.presentation.resources.ai_settings_toast_empty
import app.daylo.feature.settings.presentation.resources.ai_settings_toast_removed
import app.daylo.feature.settings.presentation.resources.ai_settings_toast_saved
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AiSettingsRoute(
    onBack: () -> Unit,
    viewModel: AiSettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AiSettingsEffect.Back -> onBack()
            AiSettingsEffect.KeySaved -> toast.show(getString(Res.string.ai_settings_toast_saved))
            AiSettingsEffect.KeyRemoved -> toast.show(getString(Res.string.ai_settings_toast_removed))
            AiSettingsEffect.KeyEmpty -> toast.show(getString(Res.string.ai_settings_toast_empty))
            is AiSettingsEffect.TestFinished -> toast.show(getString(effect.outcome.labelRes()))
        }
    }
    AiSettingsScreen(state, viewModel::onIntent)
}

@Composable
fun AiSettingsScreen(
    state: AiSettingsState,
    onIntent: (AiSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val keyField = remember(state.formVersion) { TextFieldState(state.keyInput) }
    LaunchedEffect(keyField) {
        snapshotFlow { keyField.text.toString() }.collect { onIntent(AiSettingsIntent.KeyInput(it)) }
    }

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
        item { DayloTopBar(stringResource(Res.string.ai_settings_title), onBack = { onIntent(AiSettingsIntent.Back) }) }

        item {
            DayloCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    DayloIconSquare(DayloIcons.Sparkle, DayloPalette.Aqua)
                    DayloText(stringResource(Res.string.ai_settings_intro), color = Daylo.colors.textMuted)
                }
            }
        }

        item {
            DayloCard {
                DayloSwitchRow(
                    title = stringResource(Res.string.ai_settings_enable),
                    subtitle = stringResource(Res.string.ai_settings_enable_hint),
                    checked = state.enabled,
                    onCheckedChange = { onIntent(AiSettingsIntent.ToggleEnabled(it)) },
                    color = DayloPalette.Aqua,
                )
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.ai_settings_key_section)) }
        item {
            DayloCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val hint = state.keyHint
                    DayloText(
                        text = if (hint != null) {
                            stringResource(Res.string.ai_settings_key_saved_hint, hint)
                        } else {
                            stringResource(Res.string.ai_settings_key_missing_hint)
                        },
                        style = Daylo.type.caption,
                        color = if (hint != null) DayloPalette.Green else Daylo.colors.textMuted,
                    )
                    DayloPasswordField(
                        state = keyField,
                        placeholder = stringResource(Res.string.ai_settings_key_placeholder),
                        imeAction = ImeAction.Done,
                        onKeyboardAction = { onIntent(AiSettingsIntent.SaveKey) },
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DayloPillButton(
                            text = stringResource(Res.string.ai_settings_save_key),
                            onClick = { onIntent(AiSettingsIntent.SaveKey) },
                            color = DayloPalette.Aqua,
                            compact = true,
                        )
                        if (state.hasApiKey) {
                            DayloPillButton(
                                text = stringResource(
                                    if (state.testing) Res.string.ai_settings_testing else Res.string.ai_settings_test,
                                ),
                                onClick = { onIntent(AiSettingsIntent.TestConnection) },
                                color = DayloPalette.Green,
                                compact = true,
                                enabled = !state.testing,
                            )
                            DayloPillButton(
                                text = stringResource(Res.string.ai_settings_remove_key),
                                onClick = { onIntent(AiSettingsIntent.RemoveKey) },
                                color = DayloPalette.Coral,
                                compact = true,
                            )
                        }
                    }
                    state.lastTestOutcome?.let { outcome ->
                        val color = when (outcome) {
                            AiTestOutcome.Connected -> DayloPalette.Green
                            AiTestOutcome.RateLimited,
                            AiTestOutcome.TimedOut,
                            AiTestOutcome.Offline,
                            AiTestOutcome.MissingKey,
                            -> DayloPalette.Yellow
                            AiTestOutcome.InvalidKey, AiTestOutcome.Failed -> DayloPalette.Coral
                        }
                        DayloText(
                            text = stringResource(outcome.labelRes()),
                            style = Daylo.type.caption,
                            color = color,
                        )
                    }
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.ai_settings_model_section)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloSegments(
                    options = AiModelChoice.entries,
                    selected = state.model,
                    onSelect = { onIntent(AiSettingsIntent.SelectModel(it)) },
                    label = { it.label() },
                )
                DayloText(
                    stringResource(Res.string.ai_settings_model_hint),
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.ai_settings_scopes_section)) }
        item {
            DayloText(
                stringResource(Res.string.ai_settings_scope_hint),
                style = Daylo.type.caption,
                color = Daylo.colors.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        item {
            DayloCard {
                AiPrivacyScope.entries.forEach { scope ->
                    DayloSwitchRow(
                        title = stringResource(scope.labelRes()),
                        checked = scope in state.allowedScopes,
                        onCheckedChange = { onIntent(AiSettingsIntent.ToggleScope(scope, it)) },
                        color = DayloPalette.Aqua,
                    )
                }
            }
        }

        item {
            DayloText(
                stringResource(Res.string.ai_settings_privacy_note),
                style = Daylo.type.caption,
                color = Daylo.colors.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun AiModelChoice.label(): String = when (this) {
    AiModelChoice.Hydrogen -> stringResource(Res.string.ai_settings_model_hydrogen)
    AiModelChoice.Lite -> stringResource(Res.string.ai_settings_model_lite)
}

private fun AiPrivacyScope.labelRes(): StringResource = when (this) {
    AiPrivacyScope.Medicine -> Res.string.ai_settings_scope_medicine
    AiPrivacyScope.Water -> Res.string.ai_settings_scope_water
    AiPrivacyScope.Workout -> Res.string.ai_settings_scope_workout
    AiPrivacyScope.Expenses -> Res.string.ai_settings_scope_expenses
    AiPrivacyScope.Bills -> Res.string.ai_settings_scope_bills
    AiPrivacyScope.Savings -> Res.string.ai_settings_scope_savings
    AiPrivacyScope.Reading -> Res.string.ai_settings_scope_reading
    AiPrivacyScope.Notes -> Res.string.ai_settings_scope_notes
}

private fun AiTestOutcome.labelRes(): StringResource = when (this) {
    AiTestOutcome.Connected -> Res.string.ai_settings_test_connected
    AiTestOutcome.MissingKey -> Res.string.ai_settings_test_missing
    AiTestOutcome.InvalidKey -> Res.string.ai_settings_test_invalid
    AiTestOutcome.RateLimited -> Res.string.ai_settings_test_rate_limited
    AiTestOutcome.TimedOut -> Res.string.ai_settings_test_timeout
    AiTestOutcome.Offline -> Res.string.ai_settings_test_offline
    AiTestOutcome.Failed -> Res.string.ai_settings_test_failed
}
