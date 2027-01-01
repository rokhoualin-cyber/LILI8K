package com.zizocinema.app

import java.io.ByteArrayOutputStream
import java.io.InputStream

internal const val MAX_API_RESPONSE_BYTES = 64 * 1024 * 1024

/** Reads UTF-8 API responses with a hard byte limit to avoid unbounded memory use. */
internal fun readLimitedUtf8(input: InputStream, maxBytes: Int = MAX_API_RESPONSE_BYTES): String {
    require(maxBytes > 0) { "La limite de lecture doit être positive." }
    val output = ByteArrayOutputStream(minOf(maxBytes, 8192))
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        if (count > maxBytes - total) {
            throw IllegalStateException("Réponse du serveur trop volumineuse (limite ${maxBytes / (1024 * 1024)} Mo).")
        }
        output.write(buffer, 0, count)
        total += count
    }
    return output.toString(Charsets.UTF_8.name())
}
