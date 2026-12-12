package com.lili8k.app

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Missing or unreadable expiry metadata is not evidence of expiration.
 * Only a successfully parsed expiry instant/date in the past is expired.
 */
internal fun isKnownSubscriptionExpired(expiryValue: String?, nowMillis: Long): Boolean {
    val value = expiryValue?.trim().orEmpty()
    if (value.isBlank() || value == "0" || value.equals("null", true)) return false

    val epoch = value.toLongOrNull()
    if (epoch != null) {
        if (epoch <= 0L) return false
        // An out-of-range seconds value is malformed metadata, not proof of expiry.
        if (epoch < 100_000_000_000L && epoch > Long.MAX_VALUE / 1000L) return false
        val expiryMillis = if (epoch < 100_000_000_000L) epoch * 1000L else epoch
        return expiryMillis < nowMillis
    }

    // Require the complete value to be a valid calendar date. SimpleDateFormat.parse(String)
    // alone can accept trailing garbage, which must be treated as unknown metadata.
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    val position = ParsePosition(0)
    val parsedDate = parser.parse(value, position)
        ?.takeIf { position.errorIndex < 0 && position.index == value.length }
        ?: return false

    val expiryDay = Calendar.getInstance().apply {
        time = parsedDate
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
    return expiryDay < nowMillis
}
