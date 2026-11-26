package org.openguard.domain.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinSecurityTest {

    @Test
    fun hashAndVerifyPin_succeedsForExactMatchAndFailsForWrongPin() {
        val stored = PinSecurity.hashPin("4829")
        assertTrue(PinSecurity.verifyPin("4829", stored))
        assertFalse(PinSecurity.verifyPin("4820", stored))
        assertFalse(PinSecurity.verifyPin("123", stored))
    }

    @Test
    fun hashPin_usesRandomSaltEachTime() {
        val first = PinSecurity.hashPin("1357")
        val second = PinSecurity.hashPin("1357")
        assertNotEquals(first.saltHex, second.saltHex)
        assertNotEquals(first.hashHex, second.hashHex)
        assertTrue(PinSecurity.verifyPin("1357", first))
        assertTrue(PinSecurity.verifyPin("1357", second))
    }

    @Test
    fun pairingToken_validWithinTtlAndRejectedAfterExpiry() {
        val token = PinSecurity.generatePairingToken(
            familyId = "fam-001",
            nowEpochMs = 1_000_000L,
            ttlMs = 300_000L
        )
        assertEquals(6, token.code.length)
        assertTrue(PinSecurity.isPairingTokenValid(token, token.code, 1_100_000L))
        assertFalse(PinSecurity.isPairingTokenValid(token, "000000".takeIf { it != token.code } ?: "111111", 1_100_000L))
        assertFalse(PinSecurity.isPairingTokenValid(token, token.code, 1_300_001L))
    }
}
