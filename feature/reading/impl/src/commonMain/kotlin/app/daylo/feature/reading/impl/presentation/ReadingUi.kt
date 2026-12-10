package app.daylo.feature.reading.impl.presentation

import androidx.compose.runtime.Composable
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.feature.reading.impl.domain.Book
import app.daylo.feature.reading.impl.domain.BookStatus
import app.daylo.feature.reading.impl.resources.Res
import app.daylo.feature.reading.impl.resources.reading_page
import app.daylo.feature.reading.impl.resources.reading_page_of
import app.daylo.feature.reading.impl.resources.reading_stars
import org.jetbrains.compose.resources.stringResource

/** "Page 112 of 254", or "Page 112" when the length is unknown. */
@Composable
internal fun pageText(book: Book): String {
    val numbers = LocalDayloNumbers.current
    val total = book.totalPages
    return if (total == null) {
        stringResource(Res.string.reading_page, numbers(book.currentPage.toLong()))
    } else {
        stringResource(Res.string.reading_page_of, numbers(book.currentPage.toLong()), numbers(total.toLong()))
    }
}

/** The author, and the rating of a finished book: "Marcus Aurelius · 4 of 5 stars". */
@Composable
internal fun bookSubtitle(book: Book): String? {
    val rating = book.rating?.takeIf { book.status == BookStatus.Finished }
    val parts = listOfNotNull(
        book.author.takeIf { it.isNotEmpty() },
        rating?.let { stringResource(Res.string.reading_stars, LocalDayloNumbers.current(it.toLong())) },
    )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
