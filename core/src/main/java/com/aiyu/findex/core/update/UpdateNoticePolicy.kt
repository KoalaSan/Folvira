/* SPDX-License-Identifier: Apache-2.0 */
package com.aiyu.findex.core.update

data class UpdateSnooze(val version: String?, val dismissedAt: Long)

object UpdateNoticePolicy {
    const val CHECK_INTERVAL_MS = 15L * 60L * 1000L
    const val SNOOZE_MS = 6L * 60L * 60L * 1000L

    fun key(version: Version): String =
        "${version.major}.${version.minor}.${version.patch}:${version.stage}:${version.stageNumber}"

    fun shouldPrompt(version: Version, snooze: UpdateSnooze, now: Long, manual: Boolean = false): Boolean =
        manual || key(version) != snooze.version || snooze.dismissedAt <= 0L ||
            now < snooze.dismissedAt || now - snooze.dismissedAt >= SNOOZE_MS

    /** Foreground throttle uses monotonic elapsed time, not the wall clock. */
    fun shouldCheck(lastElapsed: Long?, nowElapsed: Long): Boolean =
        lastElapsed == null || nowElapsed < lastElapsed || nowElapsed - lastElapsed >= CHECK_INTERVAL_MS
}
