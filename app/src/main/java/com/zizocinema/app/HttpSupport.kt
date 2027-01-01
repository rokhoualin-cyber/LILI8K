package com.zizocinema.app

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal const val IPTV_USER_AGENT = "VLC/3.0.20 LibVLC/3.0.20"
private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

private fun effectivePort(url: URL): Int =
    if (url.port >= 0) url.port else if (url.protocol.equals("https", true)) 443 else 80

internal fun sameHttpOrigin(first: URL, second: URL): Boolean =
    first.protocol.equals(second.protocol, true) &&
        first.host.equals(second.host, true) &&
        effectivePort(first) == effectivePort(second)

internal fun openWithRedirects(
    startUrl: String,
    maxRedirects: Int = 5,
    allowCrossHost: Boolean = true,
    configure: HttpURLConnection.() -> Unit
): HttpURLConnection {
    var current = startUrl
    repeat(maxRedirects + 1) { redirectCount ->
        val from = URL(current)
        if (!from.protocol.equals("http", true) && !from.protocol.equals("https", true)) {
            throw IOException("Adresse refusée : seul HTTP/HTTPS est autorisé.")
        }
        val connection = (from.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            configure()
        }
        val code = try { connection.responseCode } catch (error: Exception) {
            connection.disconnect()
            throw error
        }
        if (code !in REDIRECT_CODES) return connection

        val location = connection.getHeaderField("Location")
        connection.disconnect()
        if (location.isNullOrBlank()) throw IOException("Redirection invalide (HTTP $code) : adresse absente.")
        if (redirectCount >= maxRedirects) throw IOException("Trop de redirections (plus de $maxRedirects).")
        val target = URL(from, location)
        if (!target.protocol.equals("http", true) && !target.protocol.equals("https", true)) {
            throw IOException("Redirection refusée : seul HTTP/HTTPS est autorisé.")
        }
        if (from.protocol.equals("https", true) && target.protocol.equals("http", true)) {
            throw IOException("Redirection HTTPS vers HTTP refusée pour protéger les identifiants.")
        }
        if (!allowCrossHost && !sameHttpOrigin(from, target)) {
            throw IOException("Redirection vers une autre origine refusée pour protéger les identifiants.")
        }
        current = target.toExternalForm()
    }
    throw IOException("Trop de redirections.")
}
