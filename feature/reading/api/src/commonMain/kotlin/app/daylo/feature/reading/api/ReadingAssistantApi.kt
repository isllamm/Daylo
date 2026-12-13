package app.daylo.feature.reading.api

/** Reading capability exposed to the Assistant feature. */
interface ReadingAssistantApi {
    suspend fun listReadingNow(): List<BookNow>
    suspend fun finishedCountInYear(year: Int): Int
    suspend fun addPages(bookId: Long, pages: Int): BookNow?
}
