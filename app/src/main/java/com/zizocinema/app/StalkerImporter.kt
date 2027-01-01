package com.zizocinema.app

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
        var expectedPages = Int.MAX_VALUE
        val seenPages = mutableSetOf<String>()
        while (page <= expectedPages) {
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
                expectedPages = if (totalItems > 0) calculateStalkerPageCount(totalItems, pageSize) else Int.MAX_VALUE
            }
            if (data.length() == 0) break
            // Some portals ignore the page parameter and return page 1 repeatedly.
            // Stop instead of issuing up to 100 identical requests.
            val pageIdentity = stalkerPageIdentity((0 until data.length()).map { index ->
                val item = data.optJSONObject(index)
                item?.optString("id").orEmpty().ifBlank {
                    item?.optString("cmd").orEmpty().ifBlank { item?.optString("name").orEmpty().ifBlank { item?.toString().orEmpty() } }
                }
            })
            if (isRepeatedStalkerPage(page, pageIdentity, seenPages)) break
            if (pageIdentity.isNotBlank()) seenPages.add(pageIdentity)
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                transform(item)?.let(result::add)
            }
            if (page >= expectedPages) break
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
        val token = js.optString("token").ifBlank {
            throw IllegalStateException("Authentification Stalker refusée : jeton absent.")
        }
        runCatching {
            requestJson(account, token, "type=stb&action=get_profile&hd=1&stb_type=MAG254&client_type=STB&num_banks=2&auth_second_step=0&not_valid_token=0")
        }
        return token
    }

    private fun requestJson(account: StalkerAccount, token: String, query: String): JSONObject {
        val portal = ensureUrlScheme(account.portal).trimEnd('/')
        var lastRouteError: Exception? = null
        for (base in stalkerApiEndpoints(portal)) {
            try {
                return requestJsonAtEndpoint(account, token, query, portal, base)
            } catch (error: Exception) {
                if (!isStalkerRouteFallbackError(error)) throw error
                lastRouteError = error
            }
        }
        throw lastRouteError ?: IllegalStateException("Aucun endpoint Stalker utilisable.")
    }

    private fun requestJsonAtEndpoint(
        account: StalkerAccount,
        token: String,
        query: String,
        portal: String,
        base: String
    ): JSONObject {
        val separator = if (base.contains("?")) "&" else "?"
        val url = "${base}${separator}${query}&JsHttpRequest=1-xml"
        val referer = stalkerRefererUrl(portal)
        val origin = runCatching {
            val parsed = URL(portal)
            "${parsed.protocol}://${parsed.authority}"
        }.getOrDefault(portal)
        return retryTransientNetworkRequest {
            val connection = openWithRedirects(url, allowCrossHost = false) {
                connectTimeout = 20000
                readTimeout = 20000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (QtEmbedded; U; Linux; C) MAG254")
                setRequestProperty("X-User-Agent", "Model: MAG254; Link: Ethernet")
                setRequestProperty("Accept", "application/json, text/javascript, */*; q=0.01")
                setRequestProperty("Referer", referer)
                setRequestProperty("Origin", origin)
                setRequestProperty("Connection", "keep-alive")
                setRequestProperty("Cookie", "mac=${normalizeMacAddress(account.mac)}; stb_lang=en; timezone=GMT")
                if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw TransientHttpStatusException(code, "Portail Stalker : HTTP $code")
                }
                val body = connection.inputStream.use { readLimitedUtf8(it) }
                try { JSONObject(body) } catch (_: Exception) {
                    throw IllegalStateException("Réponse JSON Stalker invalide.")
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun validate(account: StalkerAccount) {
        val error = validateStalkerAccount(account)
        require(error == null) { error ?: "Compte Stalker invalide." }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())
}


internal fun stalkerApiEndpoints(portalInput: String): List<String> {
    val portal = ensureUrlScheme(portalInput).trimEnd('/')
    val parsed = URL(portal)
    val origin = "${parsed.protocol}://${parsed.authority}"
    return listOf(
        stalkerApiEndpoint(portal),
        "$origin/portal.php",
        "$origin/c/portal.php"
    ).distinct()
}

internal fun isStalkerRouteFallbackError(error: Exception): Boolean = when (error) {
    is TransientHttpStatusException -> error.statusCode in setOf(404, 405, 410)
    is IllegalStateException -> error.message == "Réponse JSON Stalker invalide."
    else -> false
}

internal fun stalkerApiEndpoint(portalInput: String): String {
    val portal = ensureUrlScheme(portalInput).trimEnd('/')
    return when {
        portal.endsWith("/load.php", ignoreCase = true) -> portal
        portal.endsWith("/c", ignoreCase = true) -> portal.removeSuffix("/c") + "/server/load.php"
        else -> portal + "/server/load.php"
    }
}

internal fun stalkerRefererUrl(portalInput: String): String {
    val portal = ensureUrlScheme(portalInput).trimEnd('/')
    return if (portal.endsWith("/c", ignoreCase = true)) "$portal/"
    else "$portal/c/"
}

internal fun calculateStalkerPageCount(totalItems: Int, pageSize: Int): Int {
    if (totalItems <= 0) return 1
    val safePageSize = pageSize.coerceAtLeast(1).toLong()
    return ((totalItems.toLong() + safePageSize - 1L) / safePageSize)
        .coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
}

internal fun stalkerPageIdentity(identifiers: List<String>): String =
    identifiers.joinToString(separator = "") { identifier -> "${identifier.length}:$identifier;" }

internal fun isRepeatedStalkerPage(page: Int, identity: String, seenPages: Set<String>): Boolean =
    page > 1 && identity.isNotBlank() && identity in seenPages


internal fun validateStalkerAccount(account: StalkerAccount): String? =
    validateSubscriptionFields("STALKER", "Portail", account.portal, "", "", account.mac)
