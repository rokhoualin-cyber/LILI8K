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

object XtreamImporter {
    fun load(account: XtreamAccount, section: String): List<M3uChannel> {
        require(account.server.startsWith("http://") || account.server.startsWith("https://")) {
            "L'adresse du serveur doit commencer par http:// ou https://."
        }
        require(account.username.isNotBlank() && account.password.isNotBlank()) {
            "Identifiants Xtream manquants."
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
                "SERIES" -> ""
                else -> "${account.server.trimEnd('/')}/live/${encode(account.username)}/${encode(account.password)}/$id.ts"
            }
            M3uChannel(name, stream, category, logo)
        }
    }

    private fun requestArray(account: XtreamAccount, action: String): List<org.json.JSONObject> {
        val base = account.server.trimEnd('/') + "/player_api.php"
        val url = base +
            "?username=${encode(account.username)}&password=${encode(account.password)}&action=$action"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 25000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "LILI8K/0.3 Android")
            instanceFollowRedirects = true
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Serveur Xtream : HTTP $code")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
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
