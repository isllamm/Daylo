package app.daylo.core.backup

import dev.whyoleg.cryptography.BinarySize.Companion.bits
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.PBKDF2
import dev.whyoleg.cryptography.algorithms.SHA256
import dev.whyoleg.cryptography.random.CryptographyRandom
import kotlinx.coroutines.CancellationException

/**
 * Locks and unlocks the backup file.
 *
 * The file is a short header, then the data locked with AES-256-GCM.
 * The key comes from the passphrase with PBKDF2-HMAC-SHA256; the header keeps the salt and the number of rounds,
 * so the rounds can go up in later versions and old files still open.
 * GCM also checks the header, so changing any byte of the file makes it fail to open.
 *
 * Layout: "DAYLOBK" (7 bytes) · format (1 byte) · rounds (4 bytes, big-endian) · salt (16 bytes) · IV + locked data + tag.
 */
internal object BackupLock {
    /** OWASP's advice for PBKDF2-HMAC-SHA256. It takes about a second on a phone, once per backup. */
    const val DEFAULT_ROUNDS = 600_000

    private val MAGIC = "DAYLOBK".encodeToByteArray()
    private const val FORMAT: Byte = 1
    private const val SALT_SIZE = 16
    private val HEADER_SIZE = MAGIC.size + 1 + 4 + SALT_SIZE

    /** The smallest locked part GCM can make: a 12-byte IV and a 16-byte tag. */
    private const val MIN_BODY_SIZE = 12 + 16

    /** Rounds outside this range mean a broken file; refusing them keeps a bad file from hanging the phone. */
    private val ROUNDS_ALLOWED = 1_000..10_000_000

    suspend fun lock(plain: ByteArray, passphrase: String, rounds: Int = DEFAULT_ROUNDS): ByteArray {
        require(rounds in ROUNDS_ALLOWED) { "rounds must be in $ROUNDS_ALLOWED, was $rounds" }
        val salt = CryptographyRandom.nextBytes(SALT_SIZE)
        val header = MAGIC + byteArrayOf(FORMAT) + rounds.toBigEndian() + salt
        val locked = key(passphrase, salt, rounds).cipher().encrypt(plain, associatedData = header)
        return header + locked
    }

    /** What is wrong with [file] that can be seen without the passphrase, or null when it looks like a backup. */
    fun inspect(file: ByteArray): BackupProblem? = when {
        file.size < MAGIC.size || !file.copyOfRange(0, MAGIC.size).contentEquals(MAGIC) -> BackupProblem.NotABackup
        file.size < HEADER_SIZE + MIN_BODY_SIZE -> BackupProblem.Damaged
        file[MAGIC.size] != FORMAT -> BackupProblem.FromNewerApp
        file.readBigEndianInt(MAGIC.size + 1) !in ROUNDS_ALLOWED -> BackupProblem.Damaged
        else -> null
    }

    /** Throws [BackupException] when the file is not a Daylo backup, is from a newer app, or the passphrase is wrong. */
    suspend fun unlock(file: ByteArray, passphrase: String): ByteArray {
        inspect(file)?.let { throw BackupException(it) }
        val rounds = file.readBigEndianInt(MAGIC.size + 1)
        val header = file.copyOfRange(0, HEADER_SIZE)
        val salt = header.copyOfRange(HEADER_SIZE - SALT_SIZE, HEADER_SIZE)
        val key = key(passphrase, salt, rounds)
        return try {
            key.cipher().decrypt(file.copyOfRange(HEADER_SIZE, file.size), associatedData = header)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            // GCM can't tell a wrong passphrase from a changed file; a wrong passphrase is far more likely.
            throw BackupException(BackupProblem.WrongPassphrase)
        }
    }

    private suspend fun key(passphrase: String, salt: ByteArray, rounds: Int): AES.GCM.Key {
        val provider = CryptographyProvider.Default
        val secret = provider.get(PBKDF2)
            .secretDerivation(SHA256, rounds, 256.bits, salt)
            .deriveSecretToByteArray(passphrase.encodeToByteArray())
        return provider.get(AES.GCM).keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, secret)
    }

    private fun Int.toBigEndian(): ByteArray = byteArrayOf((this ushr 24).toByte(), (this ushr 16).toByte(), (this ushr 8).toByte(), toByte())

    private fun ByteArray.readBigEndianInt(at: Int): Int =
        ((this[at].toInt() and 0xFF) shl 24) or
            ((this[at + 1].toInt() and 0xFF) shl 16) or
            ((this[at + 2].toInt() and 0xFF) shl 8) or
            (this[at + 3].toInt() and 0xFF)
}
