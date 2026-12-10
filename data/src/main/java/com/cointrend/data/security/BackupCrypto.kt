package com.cointrend.data.security

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based encryption of backup files.
 *
 * File format: "CTBK" | format version (1 byte) | KDF (1 byte) | iterations (4 bytes) |
 * salt (16 bytes) | AES-256-GCM data (IV + ciphertext + tag, see [AesGcm]).
 * The key is derived from the password with PBKDF2.
 */
object BackupCrypto {

    enum class Kdf(val id: Byte, val algorithm: String) {
        // PBKDF2WithHmacSHA256 is available from Android 8.0
        PBKDF2_SHA256(1, "PBKDF2WithHmacSHA256"),
        PBKDF2_SHA1(2, "PBKDF2WithHmacSHA1")
    }

    class WrongPasswordException : Exception("Wrong password or damaged file")
    class InvalidFormatException(message: String) : Exception(message)

    private val MAGIC = byteArrayOf('C'.code.toByte(), 'T'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_SIZE = 16
    private const val HEADER_SIZE = 4 + 1 + 1 + 4 + SALT_SIZE
    const val DEFAULT_ITERATIONS = 120_000

    private val secureRandom = SecureRandom()

    fun encrypt(
        plaintext: ByteArray,
        password: CharArray,
        kdf: Kdf,
        iterations: Int = DEFAULT_ITERATIONS
    ): ByteArray {
        val salt = ByteArray(SALT_SIZE).also { secureRandom.nextBytes(it) }
        val key = deriveKey(password, salt, kdf, iterations)

        val header = ByteBuffer.allocate(HEADER_SIZE)
            .put(MAGIC)
            .put(FORMAT_VERSION)
            .put(kdf.id)
            .putInt(iterations)
            .put(salt)
            .array()

        return header + AesGcm.encrypt(key, plaintext)
    }

    fun decrypt(data: ByteArray, password: CharArray): ByteArray {
        if (data.size <= HEADER_SIZE || !data.copyOfRange(0, 4).contentEquals(MAGIC)) {
            throw InvalidFormatException("This is not a CoinTrend backup file.")
        }

        val buffer = ByteBuffer.wrap(data, 4, HEADER_SIZE - 4)
        val version = buffer.get()
        if (version != FORMAT_VERSION) {
            throw InvalidFormatException("This backup was made with a newer version of the app.")
        }

        val kdfId = buffer.get()
        val kdf = Kdf.entries.firstOrNull { it.id == kdfId }
            ?: throw InvalidFormatException("Unknown backup encryption.")

        val iterations = buffer.getInt()
        if (iterations !in 1..10_000_000) {
            throw InvalidFormatException("Invalid backup header.")
        }

        val salt = ByteArray(SALT_SIZE).also { buffer.get(it) }
        val key = deriveKey(password, salt, kdf, iterations)

        return try {
            AesGcm.decrypt(key, data.copyOfRange(HEADER_SIZE, data.size))
        } catch (e: AEADBadTagException) {
            throw WrongPasswordException()
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, kdf: Kdf, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        try {
            val keyBytes = SecretKeyFactory.getInstance(kdf.algorithm).generateSecret(spec).encoded
            return SecretKeySpec(keyBytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

}
