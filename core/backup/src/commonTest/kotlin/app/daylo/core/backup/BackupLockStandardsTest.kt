package app.daylo.core.backup

import dev.whyoleg.cryptography.BinarySize.Companion.bits
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.PBKDF2
import dev.whyoleg.cryptography.algorithms.SHA256
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlinx.coroutines.test.runTest

/**
 * Published test values for the two building blocks of the backup file.
 * They run on every platform, so passing on both means Android and iPhone lock and unlock files the same way.
 */
class BackupLockStandardsTest {
    private val provider = CryptographyProvider.Default

    @Test
    fun pbkdf2Sha256MatchesTheStandard() = runTest {
        // RFC 7914, section 11 (PBKDF2-HMAC-SHA256, "passwd" / "salt", 1 round, first 32 bytes).
        val derived = provider.get(PBKDF2)
            .secretDerivation(SHA256, 1, 256.bits, "salt".encodeToByteArray())
            .deriveSecretToByteArray("passwd".encodeToByteArray())
        assertContentEquals(hex("55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc"), derived)
    }

    // A fixed IV is only safe in a test; real backups always get a fresh random one.
    @OptIn(DelicateCryptographyApi::class)
    @Test
    fun aesGcmMatchesTheStandard() = runTest {
        // "The Galois/Counter Mode of Operation", test case 16: AES-256, 96-bit IV, with associated data.
        val key = provider.get(AES.GCM).keyDecoder()
            .decodeFromByteArray(AES.Key.Format.RAW, hex("feffe9928665731c6d6a8f9467308308feffe9928665731c6d6a8f9467308308"))
        val plain = hex(
            "d9313225f88406e5a55909c5aff5269a86a7a9531534f7da2e4c303d8a318a721c3c0c95956809532fcf0e2449a6b525b16aedf5aa0de657ba637b39",
        )
        val associated = hex("feedfacedeadbeeffeedfacedeadbeefabaddad2")
        val iv = hex("cafebabefacedbaddecaf888")
        val expected = hex(
            "522dc1f099567d07f47f37a32a84427d643a8cdcbfe5c0c97598a2bd2555d1aa8cb08e48590dbb3da7b08b1056828838c5f61e6393ba7a0abcc9f662" +
                "76fc6ece0f4e1768cddf8853bb2d551b",
        )
        val cipher = key.cipher()
        assertContentEquals(expected, cipher.encryptWithIv(iv, plain, associated))
        // The backup file keeps the IV in front of the locked data; unlocking reads it from there.
        assertContentEquals(plain, cipher.decrypt(iv + expected, associated))
    }

    private fun hex(text: String): ByteArray = ByteArray(text.length / 2) { text.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}
