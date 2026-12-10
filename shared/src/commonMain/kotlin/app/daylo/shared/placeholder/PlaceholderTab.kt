package app.daylo.shared.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.shared.navigation.Tab
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.health_empty_body
import app.daylo.shared.resources.health_empty_title
import app.daylo.shared.resources.library_empty_body
import app.daylo.shared.resources.library_empty_title
import app.daylo.shared.resources.money_empty_body
import app.daylo.shared.resources.money_empty_title
import app.daylo.shared.resources.tab_health
import app.daylo.shared.resources.tab_library
import app.daylo.shared.resources.tab_money
import org.jetbrains.compose.resources.stringResource

/** Health, Money and Library before their features land (phases 2 to 5). */
@Composable
internal fun PlaceholderTab(tab: Tab) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val content = when (tab) {
        Tab.Health -> Placeholder(Res.string.tab_health, Res.string.health_empty_title, Res.string.health_empty_body, DayloIcons.Pill, DayloSection.Medicine)
        Tab.Money -> Placeholder(Res.string.tab_money, Res.string.money_empty_title, Res.string.money_empty_body, DayloIcons.Money, DayloSection.Expenses)
        Tab.Library, Tab.Today -> Placeholder(Res.string.tab_library, Res.string.library_empty_title, Res.string.library_empty_body, DayloIcons.Book, DayloSection.Reading)
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { DayloScreenHeader(stringResource(content.title)) }
        item {
            DayloCard {
                DayloEmptyState(
                    icon = content.icon,
                    color = content.section.color,
                    title = stringResource(content.emptyTitle),
                    body = stringResource(content.emptyBody),
                )
            }
        }
    }
}

private class Placeholder(
    val title: org.jetbrains.compose.resources.StringResource,
    val emptyTitle: org.jetbrains.compose.resources.StringResource,
    val emptyBody: org.jetbrains.compose.resources.StringResource,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val section: DayloSection,
)
