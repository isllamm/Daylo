package app.daylo.feature.assistant.data.photo

import app.daylo.feature.assistant.domain.repository.AssistantPhotoPicker
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.compressImage
import io.github.vinceglb.filekit.delete
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.readBytes

internal expect suspend fun openAssistantCamera(): PlatformFile?

class FileKitAssistantPhotoPicker : AssistantPhotoPicker {
    override suspend fun pick(fromCamera: Boolean): ByteArray? {
        val picked = (if (fromCamera) openAssistantCamera() else FileKit.openFilePicker(type = FileKitType.Image)) ?: return null
        val original = picked.readBytes()
        if (fromCamera) picked.delete(mustExist = false)
        return FileKit.compressImage(
            bytes = original,
            imageFormat = ImageFormat.JPEG,
            quality = QUALITY,
            maxWidth = MAX_SIDE,
            maxHeight = MAX_SIDE,
        )
    }

    private companion object {
        const val QUALITY = 78
        const val MAX_SIDE = 1280
    }
}
