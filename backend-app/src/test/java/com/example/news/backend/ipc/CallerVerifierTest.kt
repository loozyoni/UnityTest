package com.example.news.backend.ipc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallerVerifierTest {

    @Test
    fun describeCaller_includesUidAndPackages() {
        val verifier = CallerVerifier(
            packagesForUid = { arrayOf("com.example.ui") },
            allowlist = emptySet(),
        )

        val description = verifier.describeCaller(1234)

        assertTrue("expected uid in description: $description", description.contains("uid=1234"))
        assertTrue(
            "expected package in description: $description",
            description.contains("com.example.ui"),
        )
    }

    @Test
    fun describeCaller_handlesUnknownUidGracefully() {
        val verifier = CallerVerifier(
            packagesForUid = { null },
            allowlist = emptySet(),
        )
        val description = verifier.describeCaller(9999)
        assertTrue(description.contains("uid=9999"))
    }

    @Test
    fun isCallerAcceptable_withEmptyAllowlist_acceptsEverything() {
        val verifier = CallerVerifier(
            packagesForUid = { arrayOf("anything") },
            allowlist = emptySet(),
        )
        assertTrue(verifier.isCallerAcceptable(1234))
    }

    @Test
    fun isCallerAcceptable_withAllowlist_rejectsUnknownPackage() {
        val verifier = CallerVerifier(
            packagesForUid = { arrayOf("com.attacker") },
            allowlist = setOf("com.example.ui"),
        )
        assertFalse(verifier.isCallerAcceptable(1234))
    }

    @Test
    fun isCallerAcceptable_withAllowlist_acceptsListedPackage() {
        val verifier = CallerVerifier(
            packagesForUid = { arrayOf("com.example.ui", "com.other") },
            allowlist = setOf("com.example.ui"),
        )
        assertTrue(verifier.isCallerAcceptable(1234))
    }

    @Test
    fun isCallerAcceptable_withNullPackages_isRejected() {
        val verifier = CallerVerifier(
            packagesForUid = { null },
            allowlist = setOf("com.example.ui"),
        )
        assertFalse(verifier.isCallerAcceptable(1234))
    }
}
