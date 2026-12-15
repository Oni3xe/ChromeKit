package com.oni3xe.chromekit.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherTrustTest {
    private val cert = "launcher-release-cert".toByteArray()
    private val certHash = LauncherTrust.sha256(cert)
    private val pin = LauncherTrust.hex(certHash)
    private val launcher = LauncherThemeContract.LAUNCHER_PACKAGE

    @Test fun placeholderPinFailsClosed() {
        assertNull(LauncherTrust.normalizePin(LAUNCHER_CERT_SHA256_PLACEHOLDER))
        assertFalse(LauncherTrust.isTrusted(launcher, listOf(certHash), LAUNCHER_CERT_SHA256_PLACEHOLDER))
        assertFalse(LauncherTrust.isTrusted(launcher, listOf(certHash)))
    }

    @Test fun realReleasePinIsPinnedAndWellFormed() {
        assertEquals("bc51dd8ea779083cd3daff1d0d37fecbeb469c31b04167f982e86e591f96c2fc", LAUNCHER_CERT_SHA256)
        assertEquals(LAUNCHER_CERT_SHA256, LauncherTrust.normalizePin(LAUNCHER_CERT_SHA256))
        // Not the box debug key: a release build must never pin it
        assertFalse(LAUNCHER_CERT_SHA256 == LAUNCHER_DEBUG_CERT_SHA256)
        // The default pin trusts the launcher package with exactly that cert, and nothing else
        val real = LAUNCHER_CERT_SHA256.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        assertTrue(LauncherTrust.isTrusted(launcher, listOf(real)))
        assertFalse(LauncherTrust.isTrusted("com.evil.cybrlauncher", listOf(real)))
        assertFalse(LauncherTrust.isTrusted(launcher, listOf(certHash)))
    }

    @Test fun trustedWhenPackageAndCertMatch() {
        assertTrue(LauncherTrust.isTrusted(launcher, listOf(certHash), pin))
        val colons = pin.uppercase().chunked(2).joinToString(":")
        assertTrue(LauncherTrust.isTrusted(launcher, listOf(certHash), colons))
    }

    @Test fun impostorPackageOrCertIsRejected() {
        assertFalse(LauncherTrust.isTrusted("com.evil.cybrlauncher", listOf(certHash), pin))
        assertFalse(LauncherTrust.isTrusted(null, listOf(certHash), pin))
        assertFalse(LauncherTrust.isTrusted(launcher, listOf(LauncherTrust.sha256("other".toByteArray())), pin))
        assertFalse(LauncherTrust.isTrusted(launcher, emptyList(), pin))
        assertFalse(LauncherTrust.isTrusted(launcher, listOf(certHash, LauncherTrust.sha256("x".toByteArray())), pin))
    }

    @Test fun malformedPinsAreRejected() {
        assertNull(LauncherTrust.normalizePin(""))
        assertNull(LauncherTrust.normalizePin(pin.dropLast(1)))
        assertNull(LauncherTrust.normalizePin(pin.dropLast(1) + "g"))
        assertEquals(pin, LauncherTrust.normalizePin(pin.uppercase()))
    }
}
