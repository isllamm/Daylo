package app.daylo.feature.today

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
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.today.resources.Res
import app.daylo.feature.today.resources.today_empty_body
import app.daylo.feature.today.resources.today_empty_title
import app.daylo.feature.today.resources.today_greeting_afternoon
import app.daylo.feature.today.resources.today_greeting_evening
import app.daylo.feature.today.resources.today_greeting_morning
import app.daylo.feature.today.resources.today_greeting_night
import app.daylo.feature.today.resources.today_settings
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource

/** Connects the ViewModel to the screen. Navigation is passed in, so this feature knows no other feature. */
@Composable
fun TodayRoute(
    onOpenSettings: () -> Unit,
    viewModel: TodayViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(TodayIntent.Refresh) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            TodayEffect.OpenSettings -> onOpenSettings()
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
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloScreenHeader(
                title = stringResource(state.greeting.text()),
                overline = state.date?.let { DayloFormat.longDate(it, language) },
                trailing = {
                    DayloIconButton(
                        icon = DayloIcons.Settings,
                        contentDescription = stringResource(Res.string.today_settings),
                        onClick = { onIntent(TodayIntent.OpenSettings) },
                    )
                },
            )
        }
        item {
            DayloCard {
                DayloEmptyState(
                    icon = DayloIcons.Today,
                    color = DayloSection.Savings.color,
                    title = stringResource(Res.string.today_empty_title),
                    body = stringResource(Res.string.today_empty_body),
                )
            }
        }
    }
}

private fun Greeting.text() = when (this) {
    Greeting.Morning -> Res.string.today_greeting_morning
    Greeting.Afternoon -> Res.string.today_greeting_afternoon
    Greeting.Evening -> Res.string.today_greeting_evening
    Greeting.Night -> Res.string.today_greeting_night
}
