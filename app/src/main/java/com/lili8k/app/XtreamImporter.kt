package com.lili8k.app

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class XtreamAccount(
    val server: String,
    val username: String,
    val password: String
)


data class EpgProgram(
    val title: String,
    val description: String,
    val start: String,
    val end: String
)

object XtreamImporter {
    fun testConnection(account: XtreamAccount) {
        require(validateXtreamAccount(account) == null) {
            validateXtreamAccount(account) ?: "Compte Xtream invalide."
        }
        checkKnownExpiry(account)
        // Fetching categories exercises both authentication and the player API.
        requestArray(account, "get_live_categories")
    }

    fun load(account: XtreamAccount, section: String): List<M3uChannel> {
        require(validateXtreamAccount(account) == null) {
            validateXtreamAccount(account) ?: "Compte Xtream invalide."
        }
        checkKnownExpiry(account)
        require(section in setOf("LIVE TV", "FILMS", "SERIES", "KIDS", "SPORT", "REPLAY", "LIVE")) {
            "Section Xtream non prise en charge."
        }
        val action = when (section) {
            "FILMS" -> "get_vod_streams"
            "SERIES" -> "get_series"
            else -> "get_live_streams"
        }
        val categoryAction = when (section) {
            "FILMS" -> "get_vod_categories"
            "SERIES" -> "get_series_categories"
            else -> "get_live_categories"
        }
        val categories = requestArray(account, categoryAction).associate { item ->
            item.optString("category_id") to item.optString("category_name")
        }
        return requestArray(account, action).mapNotNull { item ->
            val id = item.optString(if (section == "SERIES") "series_id" else "stream_id")
            val name = item.optString("name").ifBlank { return@mapNotNull null }
            if (id.isBlank()) return@mapNotNull null
            val categoryId = item.optString("category_id")
            val category = categories[categoryId].orEmpty()
            val logo = item.optString(if (section == "SERIES") "cover" else "stream_icon")
            val stream = when (section) {
                "FILMS" -> {
                    val extension = item.optString("container_extension").ifBlank { "mp4" }
                    "${account.server.trimEnd('/')}/movie/${encode(account.username)}/${encode(account.password)}/$id.$extension"
                }
                "SERIES" -> "xtream-series://$id"
                else -> "${account.server.trimEnd('/')}/live/${encode(account.username)}/${encode(account.password)}/$id.ts"
            }
            M3uChannel(name, stream, category, logo)
        }
    }




    fun loadReplayChannels(account: XtreamAccount): List<M3uChannel> {
        require(validateXtreamAccount(account) == null) { validateXtreamAccount(account) ?: "Compte Xtream invalide." }
        checkKnownExpiry(account)
        val archived = requestArray(account, "get_live_streams").filter {
            it.optString("tv_archive") == "1" || it.optInt("tv_archive") > 0 ||
                it.optInt("tv_archive_duration") > 0
        }
        return archived.mapNotNull { item ->
            val id = item.optString("stream_id")
            val name = item.optString("name")
            if (id.isBlank() || name.isBlank()) null else M3uChannel(
                name = name,
                streamUrl = "xtream-replay://$id",
                group = "Replay disponible",
                logo = item.optString("stream_icon"),
                archiveHours = item.optInt("tv_archive_duration", 0)
            )
        }
    }

    fun buildReplayUrl(account: XtreamAccount, streamId: String, hoursAgo: Int = 2): String {
        require(validateXtreamAccount(account) == null) { validateXtreamAccount(account) ?: "Compte Xtream invalide." }
        require(hoursAgo in 1..168) { "La durée Replay doit être comprise entre 1 et 168 heures." }
        require(streamId.isNotBlank()) { "Identifiant de chaîne manquant." }
        val start = java.text.SimpleDateFormat("yyyy-MM-dd:HH-mm", java.util.Locale.US).format(
            java.util.Date(System.currentTimeMillis() - hoursAgo * 60L * 60L * 1000L)
        )
        return "${account.server.trimEnd('/')}/timeshift/${encode(account.username)}/${encode(account.password)}/$hoursAgo/$start/$streamId.ts"
    }

    fun loadShortEpg(account: XtreamAccount, streamId: String): List<EpgProgram> {
        require(validateXtreamAccount(account) == null) { validateXtreamAccount(account) ?: "Compte Xtream invalide." }
        checkKnownExpiry(account)
        require(streamId.isNotBlank()) { "Identifiant de chaîne manquant." }
        val base = account.server.trimEnd('/') + "/player_api.php"
        val url = base + "?username=${encode(account.username)}&password=${encode(account.password)}" +
            "&action=get_short_epg&stream_id=${encode(streamId)}&limit=6"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30000
            readTimeout = 18000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "LILI8K/0.4 Android")
            // Xtream credentials are in the query string; never follow redirects.
            instanceFollowRedirects = false
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Guide TV Xtream : HTTP $code")
            val root = org.json.JSONObject(connection.inputStream.use { readLimitedUtf8(it) })
            val array = root.optJSONArray("epg_listings") ?: JSONArray()
            fun decode(value: String): String = runCatching {
                String(android.util.Base64.decode(value, android.util.Base64.DEFAULT), Charsets.UTF_8)
            }.getOrDefault(value)
            return (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val title = decode(item.optString("title")).ifBlank { "Programme sans titre" }
                EpgProgram(
                    title = title,
                    description = decode(item.optString("description")),
                    start = item.optString("start").ifBlank { item.optString("start_timestamp") },
                    end = item.optString("end").ifBlank { item.optString("stop_timestamp") }
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    fun loadEpisodes(account: XtreamAccount, seriesId: String): List<M3uChannel> {
        require(validateXtreamAccount(account) == null) { validateXtreamAccount(account) ?: "Compte Xtream invalide." }
        checkKnownExpiry(account)
        require(seriesId.isNotBlank()) { "Identifiant de série manquant." }
        val base = account.server.trimEnd('/') + "/player_api.php"
        val url = base + "?username=${encode(account.username)}&password=${encode(account.password)}" +
            "&action=get_series_info&series_id=${encode(seriesId)}"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30000
            readTimeout = 25000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "LILI8K/0.3 Android")
            // Xtream credentials are in the query string; never follow redirects.
            instanceFollowRedirects = false
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Serveur Xtream : HTTP $code")
            val body = connection.inputStream.use { readLimitedUtf8(it) }
            val root = org.json.JSONObject(body)
            val episodes = root.optJSONObject("episodes")
                ?: throw IllegalStateException("Aucun épisode retourné pour cette série.")
            val result = mutableListOf<M3uChannel>()
            val seasons = episodes.keys()
            while (seasons.hasNext()) {
                val seasonKey = seasons.next()
                val seasonItems = episodes.optJSONArray(seasonKey) ?: JSONArray()
                for (i in 0 until seasonItems.length()) {
                    val item = seasonItems.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    val title = item.optString("title").ifBlank { item.optString("name").ifBlank { "Épisode ${i + 1}" } }
                    val extension = item.optString("container_extension").ifBlank { "mp4" }
                    val stream = "${account.server.trimEnd('/')}/series/${encode(account.username)}/${encode(account.password)}/$id.$extension"
                    result += M3uChannel(title, stream, "Saison $seasonKey", "")
                }
            }
            return result
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Xtream may expose exp_date in player_api.php. Missing, zero, malformed,
     * redirected or unreachable metadata is unknown and must not reject access.
     */
    private fun checkKnownExpiry(account: XtreamAccount) {
        val address = account.server.trimEnd('/') + "/player_api.php" +
            "?username=" + encode(account.username) + "&password=" + encode(account.password)
        try {
            val connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                requestMethod = "GET"
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "LILI8K/0.4 Android")
            }
            val expiry = try {
                if (connection.responseCode !in 200..299) return
                val root = org.json.JSONObject(connection.inputStream.use { readLimitedUtf8(it) })
                root.optJSONObject("user_info")?.optString("exp_date")
            } finally {
                connection.disconnect()
            }
            if (isKnownSubscriptionExpired(expiry, System.currentTimeMillis())) {
                throw IllegalStateException("Abonnement Xtream expiré selon la date fournie par le serveur.")
            }
        } catch (expired: IllegalStateException) {
            if (expired.message?.contains("Abonnement Xtream expiré") == true) throw expired
            // An unreadable server response is not proof that the subscription expired.
        } catch (_: Exception) {
            // Unknown expiry is accepted; the normal endpoint request determines reachability.
        }
    }

    private fun requestArray(account: XtreamAccount, action: String): List<org.json.JSONObject> {
        val base = account.server.trimEnd('/') + "/player_api.php"
        val url = base +
            "?username=${encode(account.username)}&password=${encode(account.password)}&action=$action"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30000
            readTimeout = 25000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "LILI8K/0.3 Android")
            // Xtream credentials are in the query string; never follow redirects.
            instanceFollowRedirects = false
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Serveur Xtream : HTTP $code")
            val body = connection.inputStream.use { readLimitedUtf8(it) }
            val array = try { JSONArray(body) } catch (_: Exception) {
                throw IllegalStateException("Réponse Xtream invalide pour $action.")
            }
            return (0 until array.length()).map { array.getJSONObject(it) }
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())
}

internal fun validateXtreamAccount(account: XtreamAccount): String? {
    val server = account.server.trim()
    if (server.isBlank()) return "Adresse du serveur Xtream manquante."
    if (server.length > 2048) return "Adresse du serveur Xtream trop longue."
    val uri = runCatching { java.net.URI(server) }.getOrNull()
        ?: return "Adresse du serveur Xtream invalide."
    if (!uri.scheme.equals("http", true) && !uri.scheme.equals("https", true)) {
        return "Le serveur Xtream doit utiliser HTTP ou HTTPS."
    }
    if (uri.host.isNullOrBlank() || uri.rawUserInfo != null) {
        return "Adresse du serveur Xtream invalide."
    }
    if (account.username.isBlank() || account.password.isBlank()) {
        return "Identifiants Xtream manquants."
    }
    if (account.username.length > 256 || account.password.length > 256) {
        return "Identifiants Xtream trop longs."
    }
    return null
}
