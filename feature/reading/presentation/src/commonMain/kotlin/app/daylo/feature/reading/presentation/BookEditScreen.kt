package app.daylo.feature.reading.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.then
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.reading.domain.model.BookError
import app.daylo.feature.reading.domain.model.BookStatus
import app.daylo.feature.reading.domain.rules.ReadingRules
import app.daylo.feature.reading.presentation.resources.Res
import app.daylo.feature.reading.presentation.resources.book_add_title
import app.daylo.feature.reading.presentation.resources.book_author
import app.daylo.feature.reading.presentation.resources.book_cancel
import app.daylo.feature.reading.presentation.resources.book_current_page
import app.daylo.feature.reading.presentation.resources.book_delete
import app.daylo.feature.reading.presentation.resources.book_delete_confirm
import app.daylo.feature.reading.presentation.resources.book_delete_yes
import app.daylo.feature.reading.presentation.resources.book_deleted
import app.daylo.feature.reading.presentation.resources.book_edit_title
import app.daylo.feature.reading.presentation.resources.book_error_page
import app.daylo.feature.reading.presentation.resources.book_error_title
import app.daylo.feature.reading.presentation.resources.book_pages
import app.daylo.feature.reading.presentation.resources.book_rate
import app.daylo.feature.reading.presentation.resources.book_rating
import app.daylo.feature.reading.presentation.resources.book_save
import app.daylo.feature.reading.presentation.resources.book_saved
import app.daylo.feature.reading.presentation.resources.book_status
import app.daylo.feature.reading.presentation.resources.book_status_finished
import app.daylo.feature.reading.presentation.resources.book_status_reading
import app.daylo.feature.reading.presentation.resources.book_status_want
import app.daylo.feature.reading.presentation.resources.book_title
import app.daylo.feature.reading.presentation.resources.book_title_hint
import app.daylo.feature.reading.presentation.resources.book_total_pages
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun BookEditRoute(
    bookId: Long?,
    onDone: () -> Unit,
    viewModel: BookEditViewModel = koinViewModel(
        key = "book-edit-${bookId ?: "new"}",
    ) { parametersOf(bookId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            BookEditEffect.Saved -> {
                toast.show(getString(Res.string.book_saved))
                onDone()
            }
            BookEditEffect.Deleted -> {
                toast.show(getString(Res.string.book_deleted))
                onDone()
            }
            BookEditEffect.Back -> onDone()
        }
    }
    BookEditScreen(state, viewModel::onIntent)
}

private val DigitsOnly = InputTransformation {
    if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
}

/** Reads digits in any script ("30" or "٣٠"). */
private fun CharSequence.toCount(): Int? =
    if (isEmpty()) null else fold(0) { total, char -> total * 10 + char.digitToInt() }

@Composable
fun BookEditScreen(
    state: BookEditState,
    onIntent: (BookEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()

    // The text boxes keep their own text; they start again only when a saved book finishes loading.
    val title = remember(state.formVersion) { TextFieldState(state.title) }
    val author = remember(state.formVersion) { TextFieldState(state.author) }
    val total = remember(state.formVersion) {
        TextFieldState(state.totalPages?.let { DayloFormat.plainNumber(it.toLong(), language) }.orEmpty())
    }
    val page = remember(state.formVersion) {
        TextFieldState(state.currentPage?.let { DayloFormat.plainNumber(it.toLong(), language) }.orEmpty())
    }
    LaunchedEffect(title) { snapshotFlow { title.text.toString() }.collect { onIntent(BookEditIntent.Title(it)) } }
    LaunchedEffect(author) { snapshotFlow { author.text.toString() }.collect { onIntent(BookEditIntent.Author(it)) } }
    LaunchedEffect(total) { snapshotFlow { total.text.toCount() }.collect { onIntent(BookEditIntent.TotalPages(it)) } }
    LaunchedEffect(page) { snapshotFlow { page.text.toCount() }.collect { onIntent(BookEditIntent.CurrentPage(it)) } }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(
                title = stringResource(if (state.isNew) Res.string.book_add_title else Res.string.book_edit_title),
                onBack = { onIntent(BookEditIntent.Back) },
            )
        }
        if (state.loading) return@LazyColumn

        item { DayloSectionLabel(stringResource(Res.string.book_title)) }
        item {
            Column(Modifier.dayloShake(BookError.TitleMissing.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloTextField(
                    state = title,
                    placeholder = stringResource(Res.string.book_title_hint),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    inputTransformation = InputTransformation.maxLengthTrim(120),
                )
                if (BookError.TitleMissing in state.errors) ErrorText(stringResource(Res.string.book_error_title))
                DayloTextField(
                    state = author,
                    placeholder = stringResource(Res.string.book_author),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    inputTransformation = InputTransformation.maxLengthTrim(80),
                )
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.book_status)) }
        item {
            DayloSegments(
                options = BookStatus.entries,
                selected = state.status,
                onSelect = { onIntent(BookEditIntent.Status(it)) },
                label = { status ->
                    stringResource(
                        when (status) {
                            BookStatus.Want -> Res.string.book_status_want
                            BookStatus.Reading -> Res.string.book_status_reading
                            BookStatus.Finished -> Res.string.book_status_finished
                        },
                    )
                },
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.book_pages)) }
        item {
            DayloCard(Modifier.dayloShake(BookError.PageAfterEnd.takeIf { it in state.errors })) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DayloText(stringResource(Res.string.book_total_pages), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                    DayloTextField(
                        state = total,
                        placeholder = numbers(254L),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        inputTransformation = InputTransformation.maxLengthTrim(5).then(DigitsOnly),
                    )
                    if (state.status == BookStatus.Reading) {
                        DayloText(stringResource(Res.string.book_current_page), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                        DayloTextField(
                            state = page,
                            placeholder = numbers(0L),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            inputTransformation = InputTransformation.maxLengthTrim(5).then(DigitsOnly),
                        )
                        if (BookError.PageAfterEnd in state.errors) ErrorText(stringResource(Res.string.book_error_page))
                    }
                }
            }
        }

        if (state.status == BookStatus.Finished) {
            item { DayloSectionLabel(stringResource(Res.string.book_rating)) }
            item { RatingRow(state.rating, onRate = { onIntent(BookEditIntent.Rate(it)) }) }
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.book_save),
                onClick = { onIntent(BookEditIntent.Save) },
                enabled = !state.saving,
                color = DayloSection.Reading.color,
                icon = DayloIcons.Check,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!state.isNew) {
            item {
                if (state.confirmDelete) {
                    DayloCard {
                        DayloText(stringResource(Res.string.book_delete_confirm), style = Daylo.type.heading)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayloPillButton(
                                text = stringResource(Res.string.book_delete_yes),
                                onClick = { onIntent(BookEditIntent.ConfirmDelete) },
                                color = DayloPalette.Coral,
                                modifier = Modifier.weight(1f),
                            )
                            DayloPillButton(
                                text = stringResource(Res.string.book_cancel),
                                onClick = { onIntent(BookEditIntent.CancelDelete) },
                                color = Daylo.colors.surfaceAlt,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    DayloPillButton(
                        text = stringResource(Res.string.book_delete),
                        onClick = { onIntent(BookEditIntent.Delete) },
                        color = Daylo.colors.surfaceAlt,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingRow(rating: Int?, onRate: (Int) -> Unit) {
    val numbers = LocalDayloNumbers.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReadingRules.RATINGS.forEach { stars ->
            val on = rating != null && stars <= rating
            DayloIconButton(
                icon = DayloIcons.Star,
                contentDescription = stringResource(Res.string.book_rate, numbers(stars.toLong())),
                onClick = { onRate(stars) },
                color = if (on) DayloSection.Bills.color else Daylo.colors.surfaceAlt,
            )
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    DayloText(text, style = Daylo.type.caption, color = DayloPalette.Coral)
}
