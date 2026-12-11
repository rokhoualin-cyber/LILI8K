package com.lili8k.app

import fi.iki.elonen.NanoHTTPD
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

data class QrIncomingSubscription(
    val name: String,
    val type: String,
    val server: String,
    val username: String,
    val password: String,
    val mac: String
)

class QrTransferServer(
    port: Int,
    private val token: String,
    private val onReceived: (QrIncomingSubscription) -> Unit
) : NanoHTTPD(port) {
    private val tokenUsed = AtomicBoolean(false)
    private val createdAtMillis = System.currentTimeMillis()


    private fun secureResponse(status: Response.IStatus, mimeType: String, body: String): Response =
        newFixedLengthResponse(status, mimeType, body).apply {
            addHeader("Cache-Control", "no-store, no-cache, must-revalidate")
            addHeader("Pragma", "no-cache")
            addHeader("X-Content-Type-Options", "nosniff")
            addHeader("Referrer-Policy", "no-referrer")
            addHeader(
                "Content-Security-Policy",
                "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'"
            )
        }

    private fun validToken(candidate: String): Boolean = MessageDigest.isEqual(
        token.toByteArray(Charsets.UTF_8), candidate.toByteArray(Charsets.UTF_8)
    )

    override fun serve(session: IHTTPSession): Response {
        if (session.method == Method.GET && session.uri == "/health") {
            val queryToken = session.parameters["token"]?.firstOrNull().orEmpty()
            return if (validToken(queryToken) && !tokenUsed.get() &&
                isQrTokenWithinLifetime(createdAtMillis, System.currentTimeMillis())) {
                secureResponse(Response.Status.OK, "text/plain", "LILI8K-QR-READY")
            } else {
                secureResponse(Response.Status.FORBIDDEN, "text/plain", "Code de jumelage invalide ou expiré.")
            }
        }
        if (session.method == Method.GET && session.uri == "/") {
            val queryToken = session.parameters["token"]?.firstOrNull().orEmpty()
            if (!validToken(queryToken) || tokenUsed.get() || !isQrTokenWithinLifetime(createdAtMillis, System.currentTimeMillis())) {
                return secureResponse(Response.Status.FORBIDDEN, "text/plain", "Code de jumelage invalide ou déjà utilisé.")
            }
            val html = """
                <!doctype html><html lang="fr"><meta name="viewport" content="width=device-width,initial-scale=1">
                <title>LILI8K - Ajouter un abonnement</title>
                <body style="font-family:Arial;background:#100d08;color:#fff;padding:22px;max-width:560px;margin:auto">
                <h2>LILI8K — Ajouter un abonnement</h2>
                <p>Connectez ce téléphone au même Wi-Fi que le téléviseur. Cette page permet uniquement d’envoyer un nouvel abonnement.</p>
                <form method="post" action="/add?token=$token">
                <label>Nom</label><input name="name" required>
                <label>Type</label><select name="type"><option>M3U</option><option>M3U8</option><option>XTREAM</option><option>STALKER</option></select>
                <label>URL serveur / playlist / portail</label><input name="server" required>
                <label>Nom d'utilisateur (Xtream)</label><input name="username">
                <label>Mot de passe (Xtream)</label><input name="password" type="password" autocomplete="new-password">
                <label>Adresse MAC (Stalker)</label><input name="mac">
                <button type="submit">Envoyer vers le téléviseur</button></form>
                <style>input,select,button{box-sizing:border-box;width:100%;padding:12px;margin:7px 0 15px;border-radius:10px;border:1px solid #C49A35}
                button{background:#C49A35;font-weight:bold}label{display:block;color:#c9c5d8}</style></body></html>
            """.trimIndent()
            return secureResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        }
        if (session.method == Method.POST && session.uri == "/add") {
            val queryToken = session.parameters["token"]?.firstOrNull().orEmpty()
            if (!validToken(queryToken) || tokenUsed.get() || !isQrTokenWithinLifetime(createdAtMillis, System.currentTimeMillis())) {
                return secureResponse(Response.Status.FORBIDDEN, "text/plain", "Code de jumelage invalide ou déjà utilisé.")
            }
            val contentLength = session.headers["content-length"]?.toLongOrNull() ?: 0L
            if (!isQrPayloadSizeAllowed(contentLength)) {
                return secureResponse(Response.Status.BAD_REQUEST, "text/plain", "Formulaire trop volumineux ou taille invalide.")
            }
            return try {
                val body = HashMap<String, String>()
                session.parseBody(body)
                val p = session.parameters
                val incoming = QrIncomingSubscription(
                    name = p["name"]?.firstOrNull().orEmpty().trim(),
                    type = p["type"]?.firstOrNull().orEmpty().uppercase(),
                    server = p["server"]?.firstOrNull().orEmpty().trim(),
                    username = p["username"]?.firstOrNull().orEmpty(),
                    password = p["password"]?.firstOrNull().orEmpty(),
                    mac = p["mac"]?.firstOrNull().orEmpty().trim().uppercase()
                )
                val validFields = incoming.name.length <= 80 && incoming.server.length <= 2048 &&
                    incoming.username.length <= 256 && incoming.password.length <= 256 &&
                    incoming.mac.length <= 32 &&
                    validateSubscriptionFields(incoming.type, incoming.name, incoming.server,
                        incoming.username, incoming.password, incoming.mac) == null
                if (!validFields) {
                    secureResponse(Response.Status.BAD_REQUEST, "text/plain", "Informations invalides ou champs obligatoires manquants.")
                } else if (!consumeQrToken(tokenUsed)) {
                    secureResponse(Response.Status.FORBIDDEN, "text/plain", "Ce QR a déjà été utilisé.")
                } else {
                    onReceived(incoming)
                    secureResponse(Response.Status.OK, "text/html; charset=utf-8",
                        "<h2>Abonnement envoyé à LILI8K.</h2><p>Ce QR est maintenant désactivé. Vous pouvez fermer cette page.</p>")
                }
            } catch (e: Exception) {
                secureResponse(Response.Status.BAD_REQUEST, "text/plain", "Échec de réception. Vérifiez les champs et réessayez.")
            }
        } else {
            return secureResponse(Response.Status.NOT_FOUND, "text/plain", "Introuvable")
        }
    }
}


internal fun consumeQrToken(tokenUsed: AtomicBoolean): Boolean = tokenUsed.compareAndSet(false, true)

internal fun isQrPayloadSizeAllowed(contentLength: Long): Boolean =
    contentLength in 1L..16_384L


internal const val QR_TOKEN_LIFETIME_MILLIS = 30 * 60 * 1000L

internal fun isQrTokenWithinLifetime(createdAtMillis: Long, nowMillis: Long): Boolean =
    nowMillis >= createdAtMillis && nowMillis - createdAtMillis < QR_TOKEN_LIFETIME_MILLIS
