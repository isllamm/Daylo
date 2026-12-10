package app.daylo.core.backup

import kotlin.time.Instant

/** Why a backup file could not be restored. */
enum class BackupProblem {
    /** The file is not a Daylo backup. */
    NotABackup,

    /** The passphrase does not open the file (or the file was changed). */
    WrongPassphrase,

    /** A newer Daylo made the file. Update the app first. */
    FromNewerApp,

    /** The file is a Daylo backup but it is broken. */
    Damaged,
}

class BackupException(val problem: BackupProblem) : Exception("Backup problem: $problem")

/** What a restore brought back. */
data class RestoredBackup(val createdAt: Instant, val itemCount: Int)

/** Makes and restores the encrypted backup file. */
interface BackupService {
    /** Everything in Daylo (all data and settings) as one file locked with [passphrase]. */
    suspend fun export(passphrase: String): ByteArray

    /** A quick look before asking for the passphrase: what is clearly wrong with [file], or null when it looks fine. */
    fun inspect(file: ByteArray): BackupProblem?

    /**
     * Opens [file] with [passphrase] and replaces everything in Daylo with what it holds, all at once:
     * if anything fails, nothing changes. Throws [BackupException].
     */
    suspend fun restore(file: ByteArray, passphrase: String): RestoredBackup

    companion object {
        /** Passphrases shorter than this are refused: the file is only as safe as its passphrase. */
        const val MIN_PASSPHRASE_LENGTH = 8

        const val FILE_EXTENSION = "daylo"
    }
}
