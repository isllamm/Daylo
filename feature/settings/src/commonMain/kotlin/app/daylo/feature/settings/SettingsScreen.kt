package app.daylo.feature.settings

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.settings.resources.Res
import app.daylo.feature.settings.resources.settings_design_system
import app.daylo.feature.settings.resources.settings_design_system_hint
import app.daylo.feature.settings.resources.settings_developer
import app.daylo.feature.settings.resources.settings_language
import app.daylo.feature.settings.resources.settings_language_arabic
import app.daylo.feature.settings.resources.settings_language_english
import app.daylo.feature.settings.resources.settings_system
import app.daylo.feature.settings.resources.settings_theme
import app.daylo.feature.settings.resources.settings_theme_dark
import app.daylo.feature.settings.resources.settings_theme_light
import app.daylo.feature.settings.resources.settings_title
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource

/** [showDeveloperTools] is true in debug builds; it adds a link to the design system gallery. */
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onOpenGallery: () -> Unit,
    showDeveloperTools: Boolean,
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.OpenGallery -> onOpenGallery()
            SettingsEffect.Back -> onBack()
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
