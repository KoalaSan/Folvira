package com.aiyu.findex.ui.components

private const val MESSAGE_LIMIT = 5_000 // Historical input length limit

/** The user's own words come first: when both do not fit, the details stay out. */
internal fun withDetails(message: String?, details: String): String {
    val text = message.orEmpty().trim()
    val full = if (text.isEmpty()) "[$details]" else "$text\n\n[$details]"
    return if (full.length <= MESSAGE_LIMIT) full else text
}
