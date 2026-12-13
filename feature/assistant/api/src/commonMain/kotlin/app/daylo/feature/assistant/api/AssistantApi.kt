package app.daylo.feature.assistant.api

import app.daylo.core.common.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class ReceiptScanCategory(
    val id: Long,
    val name: String,
)

data class ReceiptScanData(
    val amount: Money?,
    val date: LocalDate?,
    val note: String,
    val suggestedCategoryId: Long?,
    val merchant: String,
)

sealed interface ReceiptScanResult {
    data class Success(val data: ReceiptScanData) : ReceiptScanResult
    data object AiDisabled : ReceiptScanResult
    data object MissingApiKey : ReceiptScanResult
    data class RateLimited(val retryAfterSeconds: Int? = null) : ReceiptScanResult
    data object Offline : ReceiptScanResult
    data object Failed : ReceiptScanResult
}

/** Extracts expense fields from a receipt JPEG photo using Gemini. */
interface ReceiptScanner {
    fun observeReady(): Flow<Boolean>

    suspend fun scan(
        jpegBytes: ByteArray,
        categories: List<ReceiptScanCategory>,
        today: LocalDate,
        languageTag: String,
    ): ReceiptScanResult
}

data class MedicinePhotoData(
    val name: String,
    val dose: String,
    val times: List<LocalTime>,
    val durationDays: Int?,
    val strongAlert: Boolean,
)

sealed interface MedicineExtractResult {
    data class Success(val data: MedicinePhotoData) : MedicineExtractResult
    data object AiDisabled : MedicineExtractResult
    data object MissingApiKey : MedicineExtractResult
    data class RateLimited(val retryAfterSeconds: Int? = null) : MedicineExtractResult
    data object Offline : MedicineExtractResult
    data object Failed : MedicineExtractResult
}

/** Extracts printed medicine name, dosage text, and schedule from a box or prescription photo. */
interface MedicineExtractor {
    suspend fun extract(
        jpegBytes: ByteArray,
        languageTag: String,
    ): MedicineExtractResult
}

data class NoteOrganizeData(
    val suggestedTitle: String,
    val summary: String,
    val suggestedTags: List<String>,
)

sealed interface NoteOrganizeResult {
    data class Success(val data: NoteOrganizeData) : NoteOrganizeResult
    data object AiDisabled : NoteOrganizeResult
    data object MissingApiKey : NoteOrganizeResult
    data class RateLimited(val retryAfterSeconds: Int? = null) : NoteOrganizeResult
    data object Offline : NoteOrganizeResult
    data object Failed : NoteOrganizeResult
}

/** Suggests tags, concise title, and summary for a note or link. */
interface NoteOrganizer {
    fun observeReady(): Flow<Boolean>

    suspend fun organize(
        isLink: Boolean,
        title: String,
        body: String,
        url: String,
        existingTags: List<String>,
        languageTag: String,
    ): NoteOrganizeResult
}
