package com.zizocinema.app

import java.io.IOException
import java.net.MalformedURLException
import javax.net.ssl.SSLException

internal class TransientHttpStatusException(
    val statusCode: Int,
    message: String
) : IOException(message)

internal fun isRetryableNetworkHttpStatus(statusCode: Int): Boolean =
    statusCode in setOf(408, 425, 429, 500, 502, 503, 504)

internal fun isRetryableNetworkException(error: IOException): Boolean = when (error) {
    is TransientHttpStatusException -> isRetryableNetworkHttpStatus(error.statusCode)
    is MalformedURLException, is SSLException -> false
    else -> true
}

/**
 * Retries only transient transport failures and explicitly retryable HTTP statuses.
 * Authentication, permission, not-found and malformed-response failures are not retried.
 */
internal fun <T> retryTransientNetworkRequest(
    maxAttempts: Int = 3,
    retryDelayMillis: Long = 350,
    operation: () -> T
): T {
    require(maxAttempts in 1..5) { "Le nombre de tentatives doit être compris entre 1 et 5." }
    require(retryDelayMillis >= 0) { "Le délai de nouvelle tentative ne peut pas être négatif." }
    var attempt = 1
    while (true) {
        try {
            return operation()
        } catch (error: IOException) {
            if (attempt >= maxAttempts || !isRetryableNetworkException(error)) throw error
            try {
                Thread.sleep(retryDelayMillis * attempt)
            } catch (interrupted: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("Opération réseau interrompue.", interrupted)
            }
            attempt++
        }
    }
}
