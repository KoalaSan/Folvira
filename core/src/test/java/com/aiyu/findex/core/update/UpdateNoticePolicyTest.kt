package com.aiyu.findex.core.update

import org.junit.Assert.*
import org.junit.Test

class UpdateNoticePolicyTest {
    private val now = 100_000_000L
    private val version = Version.parse("0.1.2")!!
    private val snooze = UpdateSnooze(UpdateNoticePolicy.key(version), now)

    @Test fun finiteSnoozeAndManualOverride() {
        assertFalse(UpdateNoticePolicy.shouldPrompt(version, snooze, now))
        assertFalse(UpdateNoticePolicy.shouldPrompt(version, snooze, now + UpdateNoticePolicy.SNOOZE_MS - 1))
        assertTrue(UpdateNoticePolicy.shouldPrompt(version, snooze, now + UpdateNoticePolicy.SNOOZE_MS))
        assertTrue(UpdateNoticePolicy.shouldPrompt(version, snooze, now, manual = true))
    }

    @Test fun newVersionAndLegacyDismissalStillOffer() {
        assertTrue(UpdateNoticePolicy.shouldPrompt(Version.parse("0.1.3")!!, snooze, now))
        assertTrue(UpdateNoticePolicy.shouldPrompt(version, UpdateSnooze("0.1.2", 0L), now))
        assertTrue(UpdateNoticePolicy.shouldPrompt(version, snooze, now - 1))
    }

    @Test fun checkOnFirstForegroundThenThrottle() {
        assertTrue(UpdateNoticePolicy.shouldCheck(null, now))
        assertFalse(UpdateNoticePolicy.shouldCheck(now, now + 1))
        assertTrue(UpdateNoticePolicy.shouldCheck(now, now + UpdateNoticePolicy.CHECK_INTERVAL_MS))
        assertTrue(UpdateNoticePolicy.shouldCheck(now, now - 1))
    }
}
