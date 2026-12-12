package com.lili8k.app

import java.io.BufferedReader
import java.io.FilterInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.util.Locale

data class M3uChannel(
    val name: String,
    val streamUrl: String,
    val group: String,
    val logo: String,
    val archiveHours: Int = 0,
    val contentType: String = "",
    // Preserve origin credentials for merged catalog entries.
    val sourceType: String = "",
    val sourceServer: String = "",
    val sourceUsername: String = "",
    val sourcePassword: String = "",
    val sourceMac: String = ""
)

data class M3uImportResult(
    val channels: List<M3uChannel>,
    val liveCount: Int,
    val movieCount: Int,
    val seriesCount: Int
)

object M3uImporter {
    private data class CachedPlaylist(val result: M3uImportResult, val savedAtMillis: Long)
    @Volatile private var cachedPlaylist: Pair<String, CachedPlaylist>? = null
    private const val CACHE_TTL_MILLIS = 3 * 60 * 1000L

    internal fun clearCache() {
        cachedPlaylist = null
    }

    internal fun normalizePlaylistUrl(playlistUrl: String): String {
        val normalized = playlistUrl.trim()
        val validation = validateSubscriptionFields("M3U", "Playlist", normalized, "", "", "")
        require(validation == null) { validation ?: "Adresse de playlist invalide." }
        return normalized
    }

    internal fun isSafePlaylistRedirect(fromUrl: String, toUrl: String): Boolean {
        return try {
            val from = URL(fromUrl)
            val to = URL(toUrl)
            val fromHttp = from.protocol.equals("http", true) || from.protocol.equals("https", true)
            val toHttp = to.protocol.equals("http", true) || to.protocol.equals("https", true)
            fromHttp && toHttp &&
                to.host.isNotBlank() && to.userInfo == null &&
                !(from.protocol.equals("https", true) && to.protocol.equals("http", true))
        } catch (_: Exception) {
            false
        }
    }

    fun downloadAndParse(playlistUrl: String, forceRefresh: Boolean = false): M3uImportResult {
        val normalizedUrl = normalizePlaylistUrl(playlistUrl)
        val cached = cachedPlaylist
        if (!forceRefresh && cached?.first == normalizedUrl &&
            System.currentTimeMillis() - cached.second.savedAtMillis < CACHE_TTL_MILLIS
        ) return cached.second.result

        var lastTemporaryError: IllegalStateException? = null
        for (attempt in 0..2) {
            try {
                val result = downloadAndParseOnce(normalizedUrl)
                cachedPlaylist = normalizedUrl to CachedPlaylist(result, System.currentTimeMillis())
                return result
            } catch (error: IllegalStateException) {
                val temporary = isRetryablePlaylistHttpError(error.message.orEmpty())
                if (!temporary) throw error
                lastTemporaryError = error
                if (attempt < 2) Thread.sleep(1000L * (attempt + 1))
            } catch (error: java.io.IOException) {
                // DNS failures, socket timeouts and interrupted HTTP reads are transient
                // transport failures, not evidence that the playlist is invalid.
                lastTemporaryError = IllegalStateException(
                    "Connexion au serveur IPTV interrompue : " + (error.message ?: "erreur réseau"),
                    error
                )
                if (attempt < 2) Thread.sleep(1000L * (attempt + 1))
            }
        }
        if (cached?.first == normalizedUrl) return cached.second.result
        throw lastTemporaryError ?: IllegalStateException("Le serveur IPTV est temporairement indisponible.")
    }

    private fun downloadAndParseOnce(playlistUrl: String): M3uImportResult {
        var currentUrl = playlistUrl
        var redirects = 0
        while (true) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 30000
                readTimeout = 20000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "LILI8K/0.4 Android")
                setRequestProperty("Accept", "application/x-mpegURL, audio/x-mpegurl, application/vnd.apple.mpegurl, */*")
                setRequestProperty("Connection", "close")
                instanceFollowRedirects = false
            }
            try {
                val code = connection.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirection M3U invalide : adresse absente.")
                    if (redirects >= 5) throw IllegalStateException("Trop de redirections pour cette playlist.")
                    val target = URL(URL(currentUrl), location).toExternalForm()
                    if (!isSafePlaylistRedirect(currentUrl, target)) {
                        throw IllegalStateException("Redirection M3U non sécurisée : seule une destination HTTP/HTTPS sans rétrogradation HTTPS est autorisée.")
                    }
                    currentUrl = target
                    redirects++
                    continue
                }
                if (code !in 200..299) throw IllegalStateException("Le serveur a répondu HTTP $code")
                return connection.inputStream.use { input ->
                    val limited = PlaylistLimitInputStream(input, MAX_PLAYLIST_BYTES)
                    BufferedReader(InputStreamReader(limited, playlistCharset(connection.contentType))).use { reader ->
                        // Some IPTV hosts incorrectly label a real #EXTM3U response as text/html.
                        // Inspect the payload itself instead of trusting the HTTP Content-Type.
                        reader.mark(64 * 1024)
                        var firstContentLine = reader.readLine().orEmpty().trim().removePrefix("\uFEFF")
                        while (firstContentLine.isBlank()) {
                            firstContentLine = reader.readLine().orEmpty().trim().removePrefix("\uFEFF")
                            if (firstContentLine.isEmpty()) break
                        }
                        reader.reset()
                        if (isHtmlPlaylistDocument(firstContentLine)) {
                            throw IllegalStateException("Le lien renvoie une page Web (connexion ou portail), pas une playlist M3U. Vérifiez le lien M3U fourni par votre opérateur.")
                        }
                        parse(reader, currentUrl)
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    fun parse(content: String): M3uImportResult =
        parse(BufferedReader(StringReader(content)))

    internal fun parse(reader: BufferedReader): M3uImportResult = parse(reader, null)

    internal fun parse(reader: BufferedReader, playlistBaseUrl: String?): M3uImportResult {
        val channels = mutableListOf<M3uChannel>()
        var name = ""
        var group = ""
        var logo = ""
        var contentType = ""
        var headerSeen = false
        while (true) {
            val raw = reader.readLine() ?: break
            val line = raw.trim().removePrefix("\uFEFF")
            if (line.startsWith("#EXTM3U", ignoreCase = true)) headerSeen = true
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    name = displayTitle(line).ifBlank { attribute(line, "tvg-name").ifBlank { "Chaîne sans nom" } }
                    group = attribute(line, "group-title")
                    logo = attribute(line, "tvg-logo")
                    contentType = listOf("tvg-type", "content-type", "type", "vod").asSequence()
                        .map { attribute(line, it) }.firstOrNull { it.isNotBlank() }.orEmpty()
                }
                line.isNotEmpty() && !line.startsWith("#") -> {
                    val streamUrl = resolvePlaylistEntryUrl(playlistBaseUrl, line)
                    if (streamUrl != null) {
                        channels += M3uChannel(
                            name.ifBlank { streamUrl.substringAfterLast('/').substringBefore('?') },
                            streamUrl, group, logo, contentType = contentType
                        )
                    }
                    name = ""; group = ""; logo = ""; contentType = ""
                }
            }
        }
        if (!headerSeen) throw IllegalArgumentException("Format invalide : l'en-tête #EXTM3U est absent.")
        if (channels.isEmpty()) throw IllegalArgumentException("Aucun flux HTTP/HTTPS trouvé dans cette playlist.")
        fun matches(channel: M3uChannel, terms: List<String>) =
            (channel.group + " " + channel.name).containsAny(terms)
        val seriesTerms = listOf("series", "serie", "tv show", "saison", "season", "episode", "dizi", "diziler", "bolum", "sezon", "مسلسل", "مسلسلات", "موسم", "حلقة")
        val movieTerms = listOf("movie", "movies", "film", "filmler", "sinema", "vod", "cinéma", "cinema", "أفلام", "افلام", "فيلم")
        fun explicitTypeMatches(channel: M3uChannel, terms: List<String>): Boolean {
            val type = normalizeIptvLabel(channel.contentType)
            return type.isNotEmpty() && terms.any { type.contains(normalizeIptvLabel(it)) }
        }
        val seriesItems = channels.filter { explicitTypeMatches(it, seriesTerms) || matches(it, seriesTerms) }
        val movieItems = channels.filterNot { it in seriesItems }
            .filter { explicitTypeMatches(it, movieTerms) || matches(it, movieTerms) }
        val liveCount = (channels.size - seriesItems.size - movieItems.size).coerceAtLeast(0)
        return M3uImportResult(channels, liveCount, movieItems.size, seriesItems.size)
    }

    internal fun resolvePlaylistEntryUrl(baseUrl: String?, entry: String): String? {
        val candidate = entry.trim()
        if (candidate.isBlank()) return null
        val direct = runCatching { URL(candidate) }.getOrNull()
        val resolved = direct ?: run {
            val base = baseUrl?.let { runCatching { URL(it) }.getOrNull() } ?: return null
            runCatching { URL(base, candidate) }.getOrNull() ?: return null
        }
        val scheme = resolved.protocol.lowercase()
        if (scheme != "http" && scheme != "https") return null
        if (resolved.host.isBlank() || resolved.userInfo != null) return null
        val baseScheme = baseUrl?.let { runCatching { URL(it).protocol.lowercase() }.getOrNull() }
        if (baseScheme == "https" && scheme != "https") return null
        return resolved.toExternalForm()
    }

    internal const val MAX_PLAYLIST_BYTES = 128L * 1024L * 1024L

    internal fun isPlaylistSizeAllowed(totalBytes: Long): Boolean =
        totalBytes in 0L..MAX_PLAYLIST_BYTES

    private class PlaylistLimitInputStream(input: InputStream, private val limit: Long) :
        FilterInputStream(input) {
        private var total = 0L

        override fun read(): Int {
            val value = super.read()
            if (value >= 0) count(1)
            return value
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            val bytesRead = super.read(buffer, offset, length)
            if (bytesRead > 0) count(bytesRead)
            return bytesRead
        }

        private fun count(bytes: Int) {
            total += bytes.toLong()
            if (total > limit) throw IllegalStateException("Playlist trop volumineuse (limite 128 Mo).")
        }
    }

    /** Finds the EXTINF title separator without splitting commas inside quoted attributes. */
    private fun displayTitle(line: String): String {
        var quoted = false
        line.forEachIndexed { index, character ->
            if (character == '"') quoted = !quoted
            else if (character == ',' && !quoted) return line.substring(index + 1).trim()
        }
        return ""
    }

    private fun String.containsAny(terms: List<String>): Boolean {
        val normalized = normalizeIptvLabel(this)
        return terms.any { normalized.contains(normalizeIptvLabel(it)) }
    }

    private fun attribute(line: String, key: String): String {
        val regex = Regex("""(?:^|\s)$key="([^"]*)"""", RegexOption.IGNORE_CASE)
        return regex.find(line)?.groupValues?.getOrNull(1).orEmpty()
    }
}

internal fun isRetryablePlaylistHttpError(message: String): Boolean =
    Regex("HTTP (408|425|429|500|502|503|504)( |$)").containsMatchIn(message)


/** Detect an actual HTML response from its body, not a possibly incorrect HTTP Content-Type. */
internal fun isHtmlPlaylistDocument(firstContentLine: String): Boolean {
    val line = firstContentLine.trimStart().removePrefix("\uFEFF").lowercase()
    return line.startsWith("<!doctype html") ||
        line.startsWith("<html") ||
        line.startsWith("<head") ||
        line.startsWith("<body") ||
        line.startsWith("<script") ||
        line.startsWith("<?xml") && line.contains("html")
}

/** Normalize Turkish dotted/dotless letters and accents for multilingual IPTV labels. */
internal fun normalizeIptvLabel(value: String): String = value
    .lowercase(Locale.ROOT)
    .replace('ı', 'i')
    .replace('İ', 'i')
    .replace('ş', 's')
    .replace('ğ', 'g')
    .replace('ç', 'c')
    .replace('ö', 'o')
    .replace('ü', 'u')

/** IPTV servers often omit or mislabel the charset; honor a valid declared charset, else UTF-8. */
internal fun playlistCharset(contentType: String?): Charset {
    val declared = Regex("""(?i)charset\\s*=\\s*["']?([^;"'\\s]+)""")
        .find(contentType.orEmpty())?.groupValues?.getOrNull(1)
    return runCatching { if (declared.isNullOrBlank()) Charsets.UTF_8 else Charset.forName(declared) }
        .getOrDefault(Charsets.UTF_8)
}
