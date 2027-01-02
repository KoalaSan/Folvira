package es.koalasan.suite.report

import org.junit.Assert.*
import org.junit.Test

class CrashOfferPolicyTest {
    @Test fun noHistoryAndAlreadyOfferedDoNotPrompt() {
        assertFalse(CrashOfferPolicy.pending(false, 0L, -1L))
        assertFalse(CrashOfferPolicy.pending(true, 4L, 4L))
    }

    @Test fun legacyAndNewCrashesPromptUntilAcknowledged() {
        assertTrue(CrashOfferPolicy.pending(true, 0L, -1L))
        assertFalse(CrashOfferPolicy.pending(true, 0L, 0L))
        assertTrue(CrashOfferPolicy.pending(true, 5L, 4L))
        assertFalse(CrashOfferPolicy.pending(true, 5L, 5L))
    }

    @Test fun clearingDiagnosticsDoesNotRetainAPendingOffer() {
        assertFalse(CrashOfferPolicy.pending(false, 5L, 4L))
        assertTrue(CrashOfferPolicy.pending(true, 6L, 5L))
    }
}
