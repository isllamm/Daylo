package app.daylo.feature.reading.presentation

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.reading.domain.model.Book
import app.daylo.feature.reading.domain.rules.ReadingRules
import app.daylo.feature.reading.presentation.resources.Res
import app.daylo.feature.reading.presentation.resources.reading_add
import app.daylo.feature.reading.presentation.resources.reading_empty_body
import app.daylo.feature.reading.presentation.resources.reading_empty_title
import app.daylo.feature.reading.presentation.resources.reading_finished
import app.daylo.feature.reading.presentation.resources.reading_finished_this_year
import app.daylo.feature.reading.presentation.resources.reading_finished_toast
import app.daylo.feature.reading.presentation.resources.reading_mark_finished
import app.daylo.feature.reading.presentation.resources.reading_mark_finished_label
import app.daylo.feature.reading.presentation.resources.reading_more_pages
import app.daylo.feature.reading.presentation.resources.reading_more_pages_label
import app.daylo.feature.reading.presentation.resources.reading_now
import app.daylo.feature.reading.presentation.resources.reading_open
import app.daylo.feature.reading.presentation.resources.reading_want
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ReadingRoute(
    header: @Composable () -> Unit,
    onAddBook: () -> Unit,
    onOpenBook: (Long) -> Unit,
    viewModel: ReadingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ReadingEffect.Add -> onAddBook()
            is ReadingEffect.Open -> onOpenBook(effect.bookId)
            is ReadingEffect.Finished -> toast.show(getString(Res.string.reading_finished_toast, effect.title))
        }
    }
    ReadingScreen(state, viewModel::onIntent, header)
}

@Composable
fun ReadingScreen(
    state: ReadingState,
    onIntent: (ReadingIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { header() }
        if (state.loading) return@LazyColumn
        if (state.isEmpty) {
            item {
                DayloCard {
                    DayloEmptyState(
                        icon = DayloIcons.Book,
                        color = DayloSection.Reading.color,
                        title = stringResource(Res.string.reading_empty_title),
                        body = stringResource(Res.string.reading_empty_body),
                        actionText = stringResource(Res.string.reading_add),
                        onAction = { onIntent(ReadingIntent.Add) },
                    )
                }
            }
            return@LazyColumn
        }

        if (state.reading.isNotEmpty()) {
            item { DayloSectionLabel(stringResource(Res.string.reading_now)) }
            items(state.reading, key = { it.id }) { book ->
                ReadingTile(book, busy = book.id in state.busy, onIntent = onIntent)
            }
        }

        if (state.want.isNotEmpty()) {
            item { DayloSectionLabel(stringResource(Res.string.reading_want)) }
            item { BookList(state.want, onIntent) }
        }

        if (state.finished.isNotEmpty()) {
            item { DayloSectionLabel(stringResource(Res.string.reading_finished)) }
            item {
                DayloText(
                    pluralStringResource(Res.plurals.reading_finished_this_year, state.finishedThisYear, numbers(state.finishedThisYear.toLong())),
                    color = Daylo.colors.textMuted,
                )
            }
            item { BookList(state.finished, onIntent) }
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.reading_add),
                onClick = { onIntent(ReadingIntent.Add) },
                icon = DayloIcons.Plus,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ReadingTile(book: Book, busy: Boolean, onIntent: (ReadingIntent) -> Unit) {
    val accent = DayloSection.Reading.accent()
    DayloTile(
        color = accent,
        onClick = { onIntent(ReadingIntent.Open(book.id)) },
        onClickLabel = stringResource(Res.string.reading_open, book.title),
    ) {
        DayloText(book.title, style = Daylo.type.title, maxLines = 2)
        if (book.author.isNotEmpty()) DayloText(book.author, style = Daylo.type.label, color = Daylo.colors.textMuted, maxLines = 1)
        DayloProgressBar(book.progress, Modifier.padding(top = 10.dp, bottom = 4.dp), color = accent)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayloText(pageText(book), style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1, modifier = Modifier.weight(1f))
            if (book.atEnd) {
                val label = stringResource(Res.string.reading_mark_finished_label, book.title)
                DayloPillButton(
                    text = stringResource(Res.string.reading_mark_finished),
                    onClick = { onIntent(ReadingIntent.Finish(book.id)) },
                    enabled = !busy,
                    color = Daylo.colors.surfaceAlt,
                    icon = DayloIcons.Check,
                    compact = true,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            } else {
                val pages = LocalDayloNumbers.current(ReadingRules.QUICK_PAGES.toLong())
                val label = stringResource(Res.string.reading_more_pages_label, pages, book.title)
                DayloPillButton(
                    text = stringResource(Res.string.reading_more_pages, pages),
                    onClick = { onIntent(ReadingIntent.ReadMore(book.id)) },
                    enabled = !busy,
                    color = Daylo.colors.surfaceAlt,
                    compact = true,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
        }
    }
}

@Composable
private fun BookList(books: List<Book>, onIntent: (ReadingIntent) -> Unit) {
    DayloCard {
        books.forEachIndexed { index, book ->
            DayloListRow(
                title = book.title,
                subtitle = bookSubtitle(book),
                leading = { DayloIconSquare(DayloIcons.Book, DayloSection.Reading.color) },
                trailing = { DayloIcon(DayloIcons.Chevron, contentDescription = null, tint = Daylo.colors.textMuted) },
                onClick = { onIntent(ReadingIntent.Open(book.id)) },
                showDivider = index < books.lastIndex,
            )
        }
    }
}
