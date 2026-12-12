package com.lili8k.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class StalkerAccount(val portal: String, val mac: String)

object StalkerImporter {
    fun testConnection(account: StalkerAccount) {
        validate(account)
        handshake(account)
    }

    fun loadChannels(account: StalkerAccount): List<M3uChannel> {
        validate(account)
        val token = handshake(account)
        val genres = runCatching { requestJson(account, token, "type=itv&action=get_genres") }
            .getOrNull()
            ?.let { root -> root.optJSONObject("js")?.optJSONArray("data") ?: root.optJSONArray("data") }
            ?.let { array ->
                (0 until array.length()).associate { i ->
                    val item = array.optJSONObject(i) ?: JSONObject()
                    item.optString("id") to item.optString("title")
                }
            }.orEmpty()

        val pagedChannels = runCatching {
            loadPagedCatalog(
                account, token, "itv", "Le portail Stalker n'a pas retourné de catalogue de chaînes."
            ) { item ->
                val name = item.optString("name").ifBlank { item.optString("title") }
                val command = item.optString("cmd")
                if (name.isBlank() || command.isBlank()) null else {
                    val genreId = item.optString("tv_genre_id").ifBlank { item.optString("category_id") }
                    val logo = item.optString("logo").ifBlank { item.optString("logo_url") }
                    M3uChannel(name, "stalker-channel://" + encode(command), genres[genreId].orEmpty(), logo)
                }
            }
        }.getOrDefault(emptyList())
        if (pagedChannels.isNotEmpty()) return pagedChannels

        // Older portals expose live TV only through get_all_channels.
        val root = requestJson(account, token, "type=itv&action=get_all_channels")
        val js = root.optJSONObject("js") ?: root
        val data = js.optJSONArray("data")
            ?: throw IllegalStateException("Le portail Stalker n'a pas retourné de liste de chaînes.")
        return (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            val name = item.optString("name").ifBlank { item.optString("title") }
            val cmd = item.optString("cmd")
            if (name.isBlank() || cmd.isBlank()) return@mapNotNull null
            val genreId = item.optString("tv_genre_id").ifBlank { item.optString("category_id") }
            val logo = item.optString("logo").ifBlank { item.optString("logo_url") }
            M3uChannel(name, "stalker-channel://" + encode(cmd), genres[genreId].orEmpty(), logo)
        }
    }

    fun loadVodMovies(account: StalkerAccount): List<M3uChannel> {
        validate(account)
        val token = handshake(account)
        return loadPagedCatalog(
            account, token, "vod", "Le portail Stalker n'a pas retourné de catalogue VOD."
        ) { item ->
            val name = item.optString("name").ifBlank { item.optString("title") }
            val command = item.optString("cmd")
            if (name.isBlank() || command.isBlank()) null else {
                val category = item.optString("category_name").ifBlank { item.optString("genre") }
                val logo = item.optString("screenshot_uri").ifBlank { item.optString("logo") }
                M3uChannel(name, "stalker-vod://" + encode(command), category, logo)
            }
        }
    }

    fun loadSeries(account: StalkerAccount): List<M3uChannel> {
        validate(account)
        val token = handshake(account)
        return loadPagedCatalog(
            account, token, "series", "Le portail Stalker n'a pas retourné de catalogue séries."
        ) { item ->
            val name = item.optString("name").ifBlank { item.optString("title") }
            val command = item.optString("cmd")
            if (name.isBlank() || command.isBlank()) null else {
                val category = item.optString("category_name").ifBlank { item.optString("genre") }
                val logo = item.optString("screenshot_uri").ifBlank { item.optString("logo") }
                M3uChannel(name, "stalker-series://" + encode(command), category, logo)
            }
        }
    }

    private fun loadPagedCatalog(
        account: StalkerAccount,
        token: String,
        type: String,
        errorMessage: String,
        transform: (JSONObject) -> M3uChannel?
    ): List<M3uChannel> {
        val result = mutableListOf<M3uChannel>()
        var page = 1
        var expectedPages = 1
        val seenPages = mutableSetOf<String>()
        while (page <= expectedPages && page <= 100) {
            val root = requestJson(
                account, token,
                "type=$type&action=get_ordered_list&sortby=added&movie_id=0&category=*&p=$page"
            )
            val js = root.optJSONObject("js") ?: root
            val data = js.optJSONArray("data")
                ?: if (page == 1) throw IllegalStateException(errorMessage) else break
            if (page == 1) {
                val totalItems = js.optInt("total_items", 0)
                val pageSize = js.optInt("max_page_items", data.length()).coerceAtLeast(1)
                if (totalItems > 0) expectedPages = ((totalItems + pageSize - 1) / pageSize).coerceAtMost(100)
            }
            if (data.length() == 0) break
            // Some portals ignore the page parameter and return page 1 repeatedly.
            // Stop instead of issuing up to 100 identical requests.
            val pageIdentity = stalkerPageIdentity((0 until data.length()).map { index ->
                val item = data.optJSONObject(index)
                item?.optString("id").orEmpty().ifBlank {
                    item?.optString("cmd").orEmpty().ifBlank { item?.optString("name").orEmpty() }
                }
            })
            if (isRepeatedStalkerPage(page, pageIdentity, seenPages)) break
            if (pageIdentity.isNotBlank()) seenPages.add(pageIdentity)
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                transform(item)?.let(result::add)
            }
            page++
        }
        return result.distinctBy { it.streamUrl }
    }

    fun resolveSeriesStream(account: StalkerAccount, encodedCommand: String): String {
        validate(account)
        val token = handshake(account)
        val command = java.net.URLDecoder.decode(encodedCommand, Charsets.UTF_8.name())
        val query = "type=series&action=create_link&cmd=${encode(command)}&forced_storage=undefined&disable_ad=0"
        val root = requestJson(account, token, query)
        val js = root.optJSONObject("js") ?: root
        val raw = js.optString("cmd").ifBlank { js.optString("url") }
        return raw.lineSequence().map { it.trim().removePrefix("ffmpeg ").trim() }
            .firstOrNull { it.startsWith("http://", true) || it.startsWith("https://", true) }
            ?: throw IllegalStateException("Le portail n'a pas fourni de lien série valide.")
    }

    fun resolveVodStream(account: StalkerAccount, encodedCommand: String): String {
        validate(account)
        val token = handshake(account)
        val command = java.net.URLDecoder.decode(encodedCommand, Charsets.UTF_8.name())
        val query = "type=vod&action=create_link&cmd=${encode(command)}&forced_storage=undefined&disable_ad=0"
        val root = requestJson(account, token, query)
        val js = root.optJSONObject("js") ?: root
        val raw = js.optString("cmd").ifBlank { js.optString("url") }
        return raw.lineSequence().map { it.trim().removePrefix("ffmpeg ").trim() }
            .firstOrNull { it.startsWith("http://", true) || it.startsWith("https://", true) }
            ?: throw IllegalStateException("Le portail n'a pas fourni de lien VOD valide.")
    }

    fun resolveStream(account: StalkerAccount, encodedCommand: String): String {
        validate(account)
        val token = handshake(account)
        val command = java.net.URLDecoder.decode(encodedCommand, Charsets.UTF_8.name())
        val query = "type=itv&action=create_link&cmd=${encode(command)}&series=&forced_storage=undefined&disable_ad=0"
        val root = requestJson(account, token, query)
        val js = root.optJSONObject("js") ?: root
        val raw = js.optString("cmd").ifBlank { js.optString("url") }
        return raw.lineSequence().map { it.trim().removePrefix("ffmpeg ").trim() }
            .firstOrNull { it.startsWith("http://", true) || it.startsWith("https://", true) }
            ?: throw IllegalStateException("Le portail n'a pas fourni de lien vidéo valide.")
    }

    private fun handshake(account: StalkerAccount): String {
        val root = requestJson(account, "", "type=stb&action=handshake&token=")
        val js = root.optJSONObject("js") ?: root
        return js.optString("token").ifBlank {
            throw IllegalStateException("Authentification Stalker refusée : jeton absent.")
        }
    }

    private fun requestJson(account: StalkerAccount, token: String, query: String): JSONObject {
        val portal = account.portal.trim().trimEnd('/')
        return retryTransientNetworkRequest {
            var lastEndpointError: Exception? = null
            for (base in stalkerEndpointCandidates(portal)) {
                val separator = if (base.contains("?")) "&" else "?"
                val url = "${base}${separator}${query}&JsHttpRequest=1-xml"
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 30000
                    readTimeout = 25000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 (QtEmbedded; U; Linux; C) MAG254")
                    setRequestProperty("X-User-Agent", "Model: MAG254; Link: Ethernet")
                    setRequestProperty("Cookie", "mac=${account.mac}; stb_lang=en; timezone=GMT")
                    if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
                    instanceFollowRedirects = false
                }
                try {
                    val code = connection.responseCode
                    if (code == 404 || code == 405) {
                        lastEndpointError = TransientHttpStatusException(code, "Portail Stalker : HTTP $code")
                        continue
                    }
                    if (code !in 200..299) {
                        throw TransientHttpStatusException(code, "Portail Stalker : HTTP $code")
                    }
                    val body = connection.inputStream.use { readLimitedUtf8(it) }
                    try {
                        return@retryTransientNetworkRequest JSONObject(body)
                    } catch (_: Exception) {
                        lastEndpointError = IllegalStateException("Réponse JSON Stalker invalide.")
                    }
                } finally {
                    connection.disconnect()
                }
            }
            throw lastEndpointError ?: IllegalStateException("Aucun endpoint Stalker compatible trouvé.")
        }
    }

    private fun validate(account: StalkerAccount) {
        val error = validateStalkerAccount(account)
        require(error == null) { error ?: "Compte Stalker invalide." }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())
}


internal fun stalkerPageIdentity(identifiers: List<String>): String =
    identifiers.joinToString(separator = "") { identifier -> "${identifier.length}:$identifier;" }

internal fun isRepeatedStalkerPage(page: Int, identity: String, seenPages: Set<String>): Boolean =
    page > 1 && identity.isNotBlank() && identity in seenPages


internal fun validateStalkerAccount(account: StalkerAccount): String? =
    validateSubscriptionFields("STALKER", "Portail", account.portal, "", "", account.mac)

/** Candidate portal endpoints used by common MAG/Stalker installations. */
internal fun stalkerEndpointCandidates(portalUrl: String): List<String> {
    val portal = portalUrl.trim().trimEnd('/')
    if (portal.endsWith("/load.php", ignoreCase = true)) return listOf(portal)
    val candidates = when {
        portal.endsWith("/c", ignoreCase = true) ->
            listOf("$portal/server/load.php", "${portal.removeSuffix("/c")}/server/load.php")
        portal.endsWith("/stalker_portal", ignoreCase = true) ->
            listOf("$portal/server/load.php", "${portal.removeSuffix("/stalker_portal")}/server/load.php")
        else -> listOf("$portal/server/load.php", "$portal/c/server/load.php", "$portal/stalker_portal/server/load.php")
    }
    return candidates.distinct()
}
