package app.daylo.feature.reading.domain.model

import kotlinx.datetime.LocalDate

enum class BookStatus { Want, Reading, Finished }

data class Book(
    val id: Long,
    val title: String,
    val author: String,
    val status: BookStatus,
    /** Null when you don't know how long the book is. */
    val totalPages: Int?,
    val currentPage: Int,
    /** 1 to 5 stars, only for finished books. */
    val rating: Int?,
    val startedOn: LocalDate?,
    val finishedOn: LocalDate?,
) {
    val progress: Float
        get() = when {
            status == BookStatus.Finished -> 1f
            totalPages == null || totalPages <= 0 -> 0f
            else -> (currentPage.toFloat() / totalPages).coerceIn(0f, 1f)
        }

    /** At the last page, so the next step is "Finished". */
    val atEnd: Boolean get() = totalPages != null && currentPage >= totalPages
}

data class BookDraft(
    val title: String,
    val author: String,
    val status: BookStatus,
    val totalPages: Int?,
    val currentPage: Int,
    val rating: Int?,
)

enum class BookError { TitleMissing, PageAfterEnd }
