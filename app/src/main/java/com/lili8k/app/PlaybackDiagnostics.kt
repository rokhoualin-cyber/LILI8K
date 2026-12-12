package com.lili8k.app

import androidx.media3.common.PlaybackException
import androidx.media3.datasource.HttpDataSource

/**
 * Turns Media3 playback failures into actionable messages without exposing stream URLs
 * (which may contain provider credentials).
 */
internal fun liliPlaybackErrorMessage(error: PlaybackException): String {
    var cause: Throwable? = error
    while (cause != null) {
        if (cause is HttpDataSource.InvalidResponseCodeException) {
            return playbackHttpStatusMessage(cause.responseCode)
        }
        cause = cause.cause
    }
    return when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ->
            "Connexion réseau interrompue. Vérifiez Internet et la disponibilité du flux."
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ->
            "Flux multimédia invalide ou format non pris en charge."
        else ->
            "Lecture impossible (${error.errorCodeName}). Vérifiez le lien ou contactez le fournisseur."
    }
}

internal fun playbackHttpStatusMessage(statusCode: Int): String = when (statusCode) {
    401 -> "HTTP 401 : identifiants refusés ou lien de lecture non autorisé par le fournisseur."
    403 -> "HTTP 403 : accès au flux refusé par le fournisseur."
    404 -> "HTTP 404 : flux introuvable ou adresse de lecture expirée."
    408 -> "HTTP 408 : délai de réponse du serveur dépassé."
    429 -> "HTTP 429 : trop de demandes. Réessayez plus tard."
    in 500..599 -> "HTTP $statusCode : erreur temporaire du serveur IPTV."
    else -> "Erreur HTTP $statusCode pendant la lecture. Vérifiez le flux auprès du fournisseur."
}
