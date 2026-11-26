package org.openguard.domain.security

import org.openguard.domain.model.PairingToken
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Salted PBKDF2-HMAC-SHA256 PIN representation suitable for EncryptedSharedPreferences. */
data class SaltedPinHash(
    val saltHex: String,
    val hashHex: String
)

/** Cryptographic helpers for Parent PIN verification and short-lived family pairing codes. */
object PinSecurity {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()

    fun hashPin(pin: String, salt: ByteArray? = null): SaltedPinHash {
        require(pin.length in 4..12 && pin.all { it.isDigit() }) {
            "PIN must be 4 to 12 digits"
        }
        val effectiveSalt = salt ?: ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val spec = PBEKeySpec(pin.toCharArray(), effectiveSalt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            val hashBytes = factory.generateSecret(spec).encoded
            SaltedPinHash(
                saltHex = effectiveSalt.toHex(),
                hashHex = hashBytes.toHex()
            )
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPin(candidatePin: String, expected: SaltedPinHash): Boolean {
        if (candidatePin.length !in 4..12 || !candidatePin.all { it.isDigit() }) {
            return false
        }
        val saltBytes = expected.saltHex.fromHexOrNull() ?: return false
        val expectedHashBytes = expected.hashHex.fromHexOrNull() ?: return false
        val actual = hashPin(candidatePin, saltBytes)
        val actualHashBytes = actual.hashHex.fromHexOrNull() ?: return false
        return MessageDigest.isEqual(actualHashBytes, expectedHashBytes)
    }

    fun generatePairingToken(
        familyId: String,
        nowEpochMs: Long,
        ttlMs: Long = 5 * 60_000L
    ): PairingToken {
        require(familyId.isNotBlank()) { "familyId must not be blank" }
        require(ttlMs > 0L) { "ttlMs must be positive" }
        val numericCode = secureRandom.nextInt(1_000_000)
        val formatted = String.format("%06d", numericCode)
        return PairingToken(
            code = formatted,
            familyId = familyId.trim(),
            createdAtEpochMs = nowEpochMs,
            expiresAtEpochMs = nowEpochMs + ttlMs
        )
    }

    fun isPairingTokenValid(
        token: PairingToken,
        submittedCode: String,
        nowEpochMs: Long
    ): Boolean {
        if (nowEpochMs < token.createdAtEpochMs || nowEpochMs > token.expiresAtEpochMs) {
            return false
        }
        val a = token.code.trim().toByteArray(StandardCharsets.UTF_8)
        val b = submittedCode.trim().toByteArray(StandardCharsets.UTF_8)
        return a.size == 6 && MessageDigest.isEqual(a, b)
    }

    private fun ByteArray.toHex(): String =
        joinToString(separator = "") { b -> "%02x".format(b.toInt() and 0xff) }

    private fun String.fromHexOrNull(): ByteArray? {
        if (length % 2 != 0 || isEmpty()) return null
        return try {
            ByteArray(length / 2) { idx ->
                substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}
