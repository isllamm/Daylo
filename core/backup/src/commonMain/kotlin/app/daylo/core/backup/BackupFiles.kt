package app.daylo.core.backup

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.write

/** A backup file picked by the user. */
class PickedFile(val name: String, val bytes: ByteArray)

/** The phone's own "save as" and "open" screens. */
interface BackupFiles {
    /** Asks where to save [bytes]. False when the user cancels. */
    suspend fun save(bytes: ByteArray, suggestedName: String): Boolean

    /** Asks for a file. Null when the user cancels. */
    suspend fun pick(): PickedFile?
}

@Inject
@ContributesBinding(AppScope::class)
class FileKitBackupFiles : BackupFiles {
    override suspend fun save(bytes: ByteArray, suggestedName: String): Boolean {
        val file = FileKit.openFileSaver(suggestedName = suggestedName, defaultExtension = BackupService.FILE_EXTENSION) ?: return false
        file.write(bytes)
        return true
    }

    // Any file can be picked: phones don't know the ".daylo" type, and the file's first bytes say if it is a backup.
    override suspend fun pick(): PickedFile? {
        val file = FileKit.openFilePicker(type = FileKitType.File()) ?: return null
        return PickedFile(file.name, file.readBytes())
    }
}
