package app.daylo.feature.savings.presentation

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloFoilStyle
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloFoil
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.dayloTextShine
import app.daylo.core.designsystem.component.dayloTilt
import app.daylo.core.designsystem.component.rememberDayloTiltState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.moneyText
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.savings.domain.model.SavingsGoal
import app.daylo.feature.savings.domain.rules.SavingsMath
import app.daylo.feature.savings.presentation.resources.Res
import app.daylo.feature.savings.presentation.resources.savings_add
import app.daylo.feature.savings.presentation.resources.savings_added
import app.daylo.feature.savings.presentation.resources.savings_empty_body
import app.daylo.feature.savings.presentation.resources.savings_empty_title
import app.daylo.feature.savings.presentation.resources.savings_open
import app.daylo.feature.savings.presentation.resources.savings_quick_add_label
import app.daylo.feature.savings.presentation.resources.savings_reached
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** The Savings part of the Money tab. [header] is drawn at the top of the list. */
@Composable
fun SavingsRoute(
    header: @Composable () -> Unit,
    onAddGoal: () -> Unit,
    onOpenGoal: (Long) -> Unit,
    viewModel: SavingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SavingsEffect.Add -> onAddGoal()
            is SavingsEffect.Open -> onOpenGoal(effect.goalId)
            is SavingsEffect.Added -> toast.show(getString(Res.string.savings_added, effect.goalName))
        }
    }
    SavingsScreen(state, viewModel::onIntent, header)
}

@Composable
fun SavingsScreen(
    state: SavingsState,
    onIntent: (SavingsIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { header() }
        if (state.loading) {
            item { DayloLoadingCards(count = 3) }
            return@LazyColumn
        }
        if (state.goals.isEmpty()) {
            item {
                DayloCard {
                    DayloEmptyState(
                        icon = DayloIcons.Piggy,
                        color = DayloSection.Savings.color,
                        title = stringResource(Res.string.savings_empty_title),
                        body = stringResource(Res.string.savings_empty_body),
                        actionText = stringResource(Res.string.savings_add),
                        onAction = { onIntent(SavingsIntent.Add) },
                    )
                }
            }
            return@LazyColumn
        }
        items(state.goals, key = { it.id }) { goal ->
            GoalTile(goal, adding = goal.id in state.adding, onIntent = onIntent)
        }
        item {
            DayloPillButton(
                text = stringResource(Res.string.savings_add),
                onClick = { onIntent(SavingsIntent.Add) },
                icon = DayloIcons.Plus,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GoalTile(goal: SavingsGoal, adding: Boolean, onIntent: (SavingsIntent) -> Unit) {
    val accent = DayloSection.Savings.accent()
    val tilt = rememberDayloTiltState()
    var popToggle by remember { mutableStateOf(false) }
    DayloTile(
        color = accent,
        modifier = Modifier
            .dayloTilt(tilt)
            .dayloFoil(tilt, style = DayloFoilStyle.Glitter, enabled = goal.reached),
        onClick = { onIntent(SavingsIntent.Open(goal.id)) },
        onClickLabel = stringResource(Res.string.savings_open, goal.name),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayloText(goal.name, style = Daylo.type.label, color = Daylo.colors.textMuted, maxLines = 1, modifier = Modifier.weight(1f))
            DayloText(percentText(goal), style = Daylo.type.label, color = accent)
        }
        DayloText(moneyText(goal.saved, showPiasters = false), style = Daylo.type.display, maxLines = 1)
        DayloText(ofTargetText(goal), style = Daylo.type.label, color = Daylo.colors.textMuted)
        DayloProgressBar(goal.progress, Modifier.padding(top = 8.dp, bottom = 4.dp), color = accent)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val deadline = goal.deadline
            DayloText(
                if (deadline != null) byDateText(deadline) else "",
                style = Daylo.type.caption,
                color = Daylo.colors.textMuted,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (goal.reached) {
                DayloChip(
                    stringResource(Res.string.savings_reached),
                    accent,
                    modifier = Modifier.dayloTextShine(enabled = true),
                )
            } else {
                val amount = moneyTextShort(SavingsMath.QUICK_ADD)
                val label = stringResource(Res.string.savings_quick_add_label, amount, goal.name)
                DayloPillButton(
                    text = "+ $amount",
                    onClick = {
                        popToggle = !popToggle
                        onIntent(SavingsIntent.QuickAdd(goal.id))
                    },
                    enabled = !adding,
                    color = Daylo.colors.surfaceAlt,
                    compact = true,
                    modifier = Modifier
                        .dayloPop(popToggle, listOf(accent, Daylo.colors.sage))
                        .semantics { contentDescription = label },
                )
            }
        }
    }
}
