package com.cointrend.data.security

import org.junit.Test
import strikt.api.expectThat
import strikt.api.expectThrows
import strikt.assertions.contentEquals
import strikt.assertions.isEqualTo
import strikt.assertions.isNotEqualTo
import strikt.assertions.isNull
import javax.crypto.AEADBadTagException

class SecurityCryptoTest {

    @Test
    fun `AesGcm decrypts what it encrypts and uses a random IV`() {
        val key = AesGcm.generateKey()
        val plaintext = "1|0.25|94000.5|USD".toByteArray()

        val first = AesGcm.encrypt(key, plaintext)
        val second = AesGcm.encrypt(key, plaintext)

        expectThat(first.toList()).isNotEqualTo(second.toList())
        expectThat(AesGcm.decrypt(key, first)).contentEquals(plaintext)
    }

    @Test
    fun `AesGcm rejects a wrong key`() {
        val encrypted = AesGcm.encrypt(AesGcm.generateKey(), "secret".toByteArray())

        expectThrows<AEADBadTagException> {
            AesGcm.decrypt(AesGcm.generateKey(), encrypted)
        }
    }

    @Test
    fun `HoldingPayload encodes and decodes all the fields`() {
        val payload = HoldingPayload(amount = 0.00012345, averageBuyPrice = 94123.45, buyPriceCurrency = "EUR")

        expectThat(HoldingPayload.decode(payload.encode())).isEqualTo(payload)
    }

    @Test
    fun `HoldingPayload encodes and decodes a note with separators`() {
        val payload = HoldingPayload(
            amount = 1.5,
            averageBuyPrice = null,
            buyPriceCurrency = null,
            note = "Ledger | cold wallet, 100% mine %7C"
        )

        expectThat(HoldingPayload.decode(payload.encode())).isEqualTo(payload)
    }

    @Test
    fun `HoldingPayload decodes the format without note`() {
        expectThat(HoldingPayload.decode("1|2.0|100.0|USD"))
            .isEqualTo(HoldingPayload(amount = 2.0, averageBuyPrice = 100.0, buyPriceCurrency = "USD"))
    }

    @Test
    fun `HoldingPayload encodes and decodes missing buy price`() {
        val payload = HoldingPayload(amount = 3.0, averageBuyPrice = null, buyPriceCurrency = null)

        expectThat(HoldingPayload.decode(payload.encode())).isEqualTo(payload)
    }

    @Test
    fun `HoldingPayload decode returns null for invalid text`() {
        expectThat(HoldingPayload.decode("")).isNull()
        expectThat(HoldingPayload.decode("2|1.0||")).isNull()
        expectThat(HoldingPayload.decode("1|abc||")).isNull()
    }

    @Test
    fun `BackupCrypto decrypts with the right password`() {
        val content = """{"format":"cointrend-backup"}""".toByteArray()

        val encrypted = BackupCrypto.encrypt(content, "correct horse".toCharArray(), BackupCrypto.Kdf.PBKDF2_SHA256, iterations = 1_000)

        expectThat(BackupCrypto.decrypt(encrypted, "correct horse".toCharArray())).contentEquals(content)
    }

    @Test
    fun `BackupCrypto supports the SHA1 key derivation used on old Android versions`() {
        val content = "backup".toByteArray()

        val encrypted = BackupCrypto.encrypt(content, "password1".toCharArray(), BackupCrypto.Kdf.PBKDF2_SHA1, iterations = 1_000)

        expectThat(BackupCrypto.decrypt(encrypted, "password1".toCharArray())).contentEquals(content)
    }

    @Test
    fun `BackupCrypto rejects a wrong password`() {
        val encrypted = BackupCrypto.encrypt("backup".toByteArray(), "password1".toCharArray(), BackupCrypto.Kdf.PBKDF2_SHA256, iterations = 1_000)

        expectThrows<BackupCrypto.WrongPasswordException> {
            BackupCrypto.decrypt(encrypted, "password2".toCharArray())
        }
    }

    @Test
    fun `BackupCrypto rejects files that are not backups`() {
        expectThrows<BackupCrypto.InvalidFormatException> {
            BackupCrypto.decrypt("not a backup file at all, just text".toByteArray(), "password1".toCharArray())
        }
    }

}
