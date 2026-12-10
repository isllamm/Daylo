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
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.library_empty_body
import app.daylo.shared.resources.library_empty_title
import app.daylo.shared.resources.tab_library
import org.jetbrains.compose.resources.stringResource

/** The Library tab before its features land. */
@Composable
internal fun LibraryPlaceholder() {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { DayloScreenHeader(stringResource(Res.string.tab_library)) }
        item {
            DayloCard {
                DayloEmptyState(
                    icon = DayloIcons.Book,
                    color = DayloSection.Reading.color,
                    title = stringResource(Res.string.library_empty_title),
                    body = stringResource(Res.string.library_empty_body),
                )
            }
        }
    }
}
