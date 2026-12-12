package app.daylo.feature.expenses.impl.data

import app.daylo.feature.expenses.impl.domain.ReceiptPhotos
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.compressImage
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.delete
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.filesDir
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.write
import kotlin.random.Random

/** Opens the phone's camera; null on platforms without one (the desktop tests). */
internal expect suspend fun openCamera(): PlatformFile?

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class FileKitReceiptPhotos : ReceiptPhotos {
    private val folder: PlatformFile get() = FileKit.filesDir / FOLDER

    override suspend fun take(fromCamera: Boolean): ByteArray? {
        val picked = (if (fromCamera) openCamera() else FileKit.openFilePicker(type = FileKitType.Image)) ?: return null
        val original = picked.readBytes()
        // The camera writes its photo to the cache folder; it isn't needed once read.
        if (fromCamera) picked.delete(mustExist = false)
        // About 200 KB: still sharp enough to read a receipt.
        return FileKit.compressImage(original, ImageFormat.JPEG, quality = QUALITY, maxWidth = MAX_SIDE, maxHeight = MAX_SIDE)
    }

    override suspend fun save(photo: ByteArray): String {
        folder.createDirectories()
        val name = Random.nextBytes(16).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') } + ".jpg"
        (folder / name) write photo
        return name
    }

    override suspend fun load(name: String): ByteArray? {
        val file = fileOf(name) ?: return null
        return if (file.exists()) file.readBytes() else null
    }

    override suspend fun delete(name: String) {
        fileOf(name)?.delete(mustExist = false)
    }

    /** Names come from the database, which a restored backup fills: only names Daylo makes are used. */
    private fun fileOf(name: String): PlatformFile? = if (NAME.matches(name)) folder / name else null

    private companion object {
        const val FOLDER = "receipts"
        const val QUALITY = 80
        const val MAX_SIDE = 1600
        val NAME = Regex("[0-9a-f]{32}\\.jpg")
    }
}
