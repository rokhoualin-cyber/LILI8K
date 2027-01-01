package com.zizocinema.app

import java.net.URL

/**
 * Shared validation for subscription forms and phone-to-TV QR transfers.
 * Only HTTP(S) endpoints are accepted; credentials are validated by source type.
 */
internal fun validateSubscriptionFields(
    type: String,
    name: String,
    server: String,
    username: String,
    password: String,
    mac: String
): String? {
    if (name.trim().isBlank()) return "Veuillez saisir un nom pour l'abonnement."
    if (name.trim().length > 80) return "Le nom de l'abonnement est trop long (80 caractères maximum)."
    if (server.trim().isBlank()) return "Veuillez saisir l'adresse du serveur ou de la playlist."
    if (server.trim().length > 2048) return "L'adresse du serveur est trop longue."

    val uri = runCatching { URL(server.trim()) }.getOrNull()
        ?: return "Adresse invalide. Vérifiez le lien du serveur."
    if (!uri.protocol.equals("http", true) && !uri.protocol.equals("https", true)) {
        return "L'adresse doit commencer par http:// ou https://."
    }
    if (uri.host.isNullOrBlank() || uri.userInfo != null ||
        (uri.port != -1 && uri.port !in 1..65535)
    ) {
        return "Adresse du serveur invalide. Vérifiez le nom d'hôte et le port."
    }

    return when (type.uppercase()) {
        "M3U", "M3U8" -> null
        "XTREAM" -> when {
            username.isBlank() -> "Saisissez le nom d'utilisateur Xtream."
            password.isBlank() -> "Saisissez le mot de passe Xtream."
            username.length > 256 || password.length > 256 -> "Les identifiants Xtream sont trop longs."
            else -> null
        }
        "STALKER" -> when {
            !Regex("(?i)^([0-9a-f]{2}:){5}[0-9a-f]{2}$").matches(normalizeMacAddress(mac)) ->
                "Adresse MAC invalide. Format attendu : 00:1A:79:XX:XX:XX."
            else -> null
        }
        else -> "Type d'abonnement non pris en charge."
    }
}
