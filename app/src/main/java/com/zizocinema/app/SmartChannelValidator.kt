package com.zizocinema.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

enum class ChannelHealth { WORKING, FAILED, SLOW, UNVERIFIED }

enum class ChannelCategory { LIVE, MOVIES, SERIES, OTHER }

data class ChannelTestConfig(
    val connectTimeoutMs: Int = 6_000,
    val readTimeoutMs: Int = 6_000,
    val slowThresholdMs: Long = 2_500L,
    val maxConcurrency: Int = 6,
    val maxRetries: Int = 1,
    val retryDelayMs: Long = 150L,
    val sampleBytes: Int = 4_096,
    /** Int.MAX_VALUE means every channel is tested. Smaller values keep the remainder visibly UNVERIFIED. */
    val maxChannels: Int = Int.MAX_VALUE
)

data class ChannelProbeOutcome(
    /** Connection + first bytes success. It does NOT imply playback works. */
    val healthy: Boolean,
    val slow: Boolean = false,
    /** True when the input could not be tested at all (unsupported/encrypted). */
    val unverified: Boolean = false,
    val httpCode: Int? = null,
    val elapsedMs: Long = 0L,
    val reason: String = "",
    val transient: Boolean = false,
    /** HTTP connection and payload started arriving. */
    val connected: Boolean = healthy,
    /** The payload was positively identified as a playable TS/MP4/HLS stream. */
    val playbackVerified: Boolean = healthy && !unverified
)

interface ChannelProbe {
    suspend fun test(url: String, config: ChannelTestConfig): ChannelProbeOutcome
}

data class ChannelTestReport(
    val channel: M3uChannel,
    val category: ChannelCategory,
    val health: ChannelHealth,
    val httpCode: Int? = null,
    val attempts: Int = 0,
    val elapsedMs: Long = 0L,
    val reason: String = "",
    val connected: Boolean = false,
    val playbackVerified: Boolean = false,
    /** HTTP URL actually probed; used for direct playback of verified channels. */
    val resolvedUrl: String? = null
)

data class ChannelTestSummary(
    val total: Int,
    val working: Int,
    val slow: Int,
    val failed: Int,
    val unverified: Int
)

enum class StreamPayload { TS, MP4, HLS, HTML, UNKNOWN, EMPTY }

/**
 * Classifies a channel from explicit metadata when present, then from its URL shape and group/name.
 * It never drops an entry: uncertain channels remain LIVE rather than being filtered out.
 */
internal fun detectChannelCategory(channel: M3uChannel): ChannelCategory {
    val type = channel.contentType.lowercase()
    val url = channel.streamUrl.lowercase()
    val group = channel.group.lowercase()
    val name = channel.name.lowercase()
    if (url.startsWith("series/") || url.contains("/series/") || url.startsWith("xtream-series://") ||
        url.startsWith("stalker-series://") || type.contains("series") || type.contains("série") ||
        group.contains("series") || group.contains("série") || group.contains("مسلسلات") || group.contains("مسلسل")
    ) return ChannelCategory.SERIES
    if (type.contains("movie") || type.contains("vod") || type.contains("film") ||
        url.contains("/movie/") || url.startsWith("stalker-vod://") ||
        group.contains("film") || group.contains("cinema") || group.contains("cinéma") || group.contains("vod") ||
        group.contains("movie") || group.contains("افلام") || group.contains("أفلام") || group.contains("سينما")
    ) return ChannelCategory.MOVIES
    if (type.contains("live") || type.contains("direct") || type.contains("tv") ||
        group.contains("live") || group.contains("direct") || group.contains("news") || group.contains("sport") ||
        group.contains("رياضة") || group.contains("أخبار") || group.contains("قنوات") ||
        url.contains("/live/") || url.startsWith("stalker-channel://") ||
        url.substringBefore('?').endsWith(".ts") || name.contains(" tv") || name.endsWith("tv")
    ) return ChannelCategory.LIVE
    return ChannelCategory.LIVE
}

internal fun isHttpStreamUrl(value: String): Boolean {
    val parsed = runCatching { URL(value.trim()) }.getOrNull() ?: return false
    return (parsed.protocol.equals("http", true) || parsed.protocol.equals("https", true)) &&
        !parsed.host.isNullOrBlank()
}

internal fun classifyProbeException(error: Throwable, config: ChannelTestConfig): ChannelProbeOutcome {
    val message = error.message.orEmpty().lowercase()
    return when {
        error is UnknownHostException || message.contains("unable to resolve host") || message.contains("no address associated") ->
            ChannelProbeOutcome(false, reason = "DNS : hôte introuvable. Vérifiez l'adresse du serveur ou la connexion.", transient = false)
        error is SocketTimeoutException || message.contains("timed out") || message.contains("timeout") ->
            ChannelProbeOutcome(false, reason = "Délai dépassé (serveur lent ou injoignable).", transient = true)
        error is SSLException || message.contains("certificate") || message.contains("certificat") || message.contains("ssl") || message.contains("tls") ->
            ChannelProbeOutcome(false, reason = "Erreur TLS/certificat : vérifiez l'adresse HTTPS et la date de l'appareil.", transient = false)
        message.contains("redirection") || message.contains("redirect") ->
            ChannelProbeOutcome(false, reason = "Redirection refusée ou invalide.", transient = false)
        error is IOException ->
            ChannelProbeOutcome(false, reason = "Erreur réseau : ${error.message ?: "connexion interrompue"}.", transient = true)
        else -> ChannelProbeOutcome(false, reason = "Erreur de lecture : ${error.message ?: error.javaClass.simpleName}.", transient = false)
    }
}

/** Identifies the actual stream payload. A 200 response alone is never considered playable. */
internal fun classifyStreamPayload(sample: ByteArray, length: Int, contentType: String = ""): StreamPayload {
    val len = length.coerceIn(0, sample.size)
    if (len == 0) return StreamPayload.EMPTY
    val type = contentType.lowercase()
    val text = String(sample, 0, minOf(len, 1024), Charsets.UTF_8).trimStart().removePrefix("\uFEFF").trimStart()
    // Binary container signatures are checked before trusting a possibly wrong Content-Type.
    if (text.startsWith("#EXTM3U")) return StreamPayload.HLS
    // MPEG-TS: sync byte 0x47 every 188 bytes.
    if (len >= 189 && sample[0].toInt() and 0xFF == 0x47 && sample[188].toInt() and 0xFF == 0x47) return StreamPayload.TS
    if (len >= 1 && sample[0].toInt() and 0xFF == 0x47 && type.contains("mpeg")) return StreamPayload.TS
    // ISO BMFF (MP4/fMP4): box type at offset 4.
    if (len >= 12) {
        val box = String(sample, 4, 4, Charsets.US_ASCII)
        if (box in setOf("ftyp", "styp", "moof", "moov", "sidx", "free", "mdat")) return StreamPayload.MP4
    }
    if (text.startsWith("<")) return StreamPayload.HTML
    if (type.contains("html") || type.contains("text/")) return StreamPayload.HTML
    return StreamPayload.UNKNOWN
}

/** Returns the first non-comment URI line of an M3U8 playlist. */
internal fun firstPlaylistUri(playlist: String): String? =
    playlist.lineSequence().map { it.trim().removePrefix("\uFEFF").trim() }
        .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }

internal fun firstPlaylistUriForTag(playlist: String, tag: String): String? {
    val lines = playlist.lineSequence().map { it.trim().removePrefix("\uFEFF").trim() }.filter { it.isNotEmpty() }.toList()
    val index = lines.indexOfFirst { it.startsWith(tag) }
    if (index < 0) return null
    return lines.drop(index + 1).firstOrNull { !it.startsWith("#") }
}

internal fun playlistIsEncrypted(playlist: String): Boolean =
    Regex("#EXT-X-(?:SESSION-)?KEY:[^\\r\\n]*METHOD=([A-Za-z0-9-]+)").findAll(playlist)
        .any { it.groupValues[1].equals("AES-128", true) || it.groupValues[1].equals("SAMPLE-AES", true) }

/**
 * Probes the beginning of a stream. It never downloads a full channel:
 * HTTP status -> first bytes -> container/HLS validation -> first HLS segment sample.
 */
object SmartHttpChannelProbe : ChannelProbe {
    private const val MAX_PLAYLIST_BYTES = 65_536
    private const val MAX_SEGMENT_SAMPLE = 8_192

    override suspend fun test(url: String, config: ChannelTestConfig): ChannelProbeOutcome = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        try {
            val path = runCatching { URL(url).path }.getOrDefault(url).lowercase()
            val expectsHls = path.endsWith(".m3u8")
            val initialLimit = config.sampleBytes.coerceIn(1, 65_536)
            val first = readSample(url, if (expectsHls) MAX_PLAYLIST_BYTES else initialLimit, config, allowPlaylistContinuation = true)
            if (first.code !in 200..299) {
                val transient = first.code == 408 || first.code == 425 || first.code == 429 || first.code in 500..599
                return@withContext ChannelProbeOutcome(
                    healthy = false,
                    httpCode = first.code,
                    elapsedMs = elapsedMillis(started),
                    reason = if (transient) "Erreur serveur temporaire HTTP ${first.code}." else "Le serveur a refusé le flux (HTTP ${first.code}).",
                    transient = transient,
                    connected = false,
                    playbackVerified = false
                )
            }
            if (first.length <= 0) {
                return@withContext ChannelProbeOutcome(
                    healthy = false,
                    httpCode = first.code,
                    elapsedMs = elapsedMillis(started),
                    reason = "Flux vide : le serveur n'a envoyé aucune donnée.",
                    transient = true,
                    connected = false,
                    playbackVerified = false
                )
            }
            val payload = classifyStreamPayload(first.bytes, first.length, first.contentType)
            when {
                payload == StreamPayload.HTML -> ChannelProbeOutcome(
                    healthy = false, httpCode = first.code, elapsedMs = elapsedMillis(started),
                    reason = "Le serveur a renvoyé une page HTML au lieu d'un flux vidéo.", transient = false,
                    connected = true, playbackVerified = false
                )
                payload == StreamPayload.HLS -> {
                    val firstPlaylist = String(first.bytes, 0, first.length, Charsets.UTF_8)
                    if (!firstPlaylist.contains("#EXTM3U")) {
                        ChannelProbeOutcome(
                            healthy = false, httpCode = first.code, elapsedMs = elapsedMillis(started),
                            reason = "Playlist HLS/M3U8 invalide : en-tête #EXTM3U absent.", transient = false,
                            connected = true, playbackVerified = false
                        )
                    } else {
                        verifyHls(url, firstPlaylist, config, started)
                    }
                }
                expectsHls -> ChannelProbeOutcome(
                    healthy = false, httpCode = first.code, elapsedMs = elapsedMillis(started),
                    reason = "Playlist HLS/M3U8 invalide : #EXTM3U absent.", transient = false,
                    connected = true, playbackVerified = false
                )
                payload == StreamPayload.TS || payload == StreamPayload.MP4 -> finishSuccess(first.code, started, config, payload)
                else -> ChannelProbeOutcome(
                    healthy = false, httpCode = first.code, elapsedMs = elapsedMillis(started),
                    reason = "Connecté, mais le flux n'est pas un TS, MP4 ou HLS identifiable.", transient = false,
                    unverified = true, connected = true, playbackVerified = false
                )
            }
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            classifyProbeException(error, config)
        }
    }

    private suspend fun verifyHls(baseUrl: String, initialPlaylist: String, config: ChannelTestConfig, started: Long): ChannelProbeOutcome {
        var playlist = initialPlaylist
        var playlistUrl = baseUrl
        val elapsedStart = elapsedMillis(started)
        if (playlist.contains("#EXT-X-STREAM-INF")) {
            val variant = firstPlaylistUriForTag(playlist, "#EXT-X-STREAM-INF")
                ?: return hlsFailure(elapsedStart, "Playlist maître HLS sans variante.")
            val variantUrl = resolveUrl(playlistUrl, variant) ?: return hlsFailure(elapsedStart, "URL de variante HLS invalide.")
            val variantSample = readSample(variantUrl, MAX_PLAYLIST_BYTES, config, allowPlaylistContinuation = true)
            if (variantSample.code !in 200..299 || variantSample.length <= 0) {
                return hlsFailure(elapsedStart, "Variante HLS indisponible (HTTP ${variantSample.code}).", transient = variantSample.code in 500..599 || variantSample.code == 408 || variantSample.code == 429)
            }
            playlist = String(variantSample.bytes, 0, variantSample.length, Charsets.UTF_8)
            playlistUrl = variantUrl
        }
        if (!playlist.contains("#EXTM3U")) return hlsFailure(elapsedStart, "Playlist HLS invalide (#EXTM3U absent).")
        if (playlist.contains("#EXT-X-ENDLIST") && !playlist.contains("#EXTINF")) {
            return hlsFailure(elapsedStart, "Playlist HLS vide : aucun segment.")
        }
        val media = firstPlaylistUri(playlist)
            ?: return hlsFailure(elapsedStart, "Playlist HLS sans segment média.")
        val segmentUrl = resolveUrl(playlistUrl, media) ?: return hlsFailure(elapsedStart, "URL de segment HLS invalide.")
        val segment = readSample(segmentUrl, MAX_SEGMENT_SAMPLE, config, allowPlaylistContinuation = false)
        if (segment.code !in 200..299 || segment.length <= 0) {
            return hlsFailure(
                elapsedStart,
                if (segment.code !in 200..299) "Segment HLS refusé (HTTP ${segment.code})." else "Segment HLS vide.",
                transient = segment.code in 500..599 || segment.code == 408 || segment.code == 429
            )
        }
        val segmentType = classifyStreamPayload(segment.bytes, segment.length, segment.contentType)
        if (segmentType == StreamPayload.HTML) return hlsFailure(elapsedStart, "Le segment HLS est une page HTML, pas une vidéo.")
        if (segmentType != StreamPayload.TS && segmentType != StreamPayload.MP4 && segmentType != StreamPayload.HLS) {
            if (playlistIsEncrypted(playlist)) {
                return ChannelProbeOutcome(
                    healthy = false, elapsedMs = elapsedStart,
                    reason = "Segment HLS chiffré (AES) : lecture non vérifiable hors lecteur.", transient = false,
                    unverified = true, connected = true, playbackVerified = false
                )
            }
            return ChannelProbeOutcome(
                healthy = false, elapsedMs = elapsedStart,
                reason = "Segment HLS reçu mais format vidéo non reconnu.", transient = false,
                unverified = true, connected = true, playbackVerified = false
            )
        }
        return finishSuccess(200, started, config, StreamPayload.HLS)
    }

    private fun hlsFailure(elapsedMs: Long, reason: String, transient: Boolean = false): ChannelProbeOutcome =
        ChannelProbeOutcome(
            healthy = false, elapsedMs = elapsedMs, reason = reason, transient = transient,
            connected = true, playbackVerified = false
        )

    private fun finishSuccess(httpCode: Int, started: Long, config: ChannelTestConfig, payload: StreamPayload): ChannelProbeOutcome {
        val elapsed = elapsedMillis(started)
        val slow = elapsed > config.slowThresholdMs
        return ChannelProbeOutcome(
            healthy = true,
            slow = slow,
            httpCode = httpCode,
            elapsedMs = elapsed,
            reason = if (slow) "Flux ${payload.name} lisible mais lent (${elapsed} ms)." else "",
            connected = true,
            playbackVerified = true
        )
    }

    private data class Sample(val code: Int, val bytes: ByteArray, val length: Int, val contentType: String)

    private fun readSample(url: String, limit: Int, config: ChannelTestConfig, allowPlaylistContinuation: Boolean): Sample {
        var connection: HttpURLConnection? = null
        try {
            connection = openWithRedirects(url, maxRedirects = 4, allowCrossHost = true) {
                connectTimeout = config.connectTimeoutMs
                readTimeout = config.readTimeoutMs
                requestMethod = "GET"
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", IPTV_USER_AGENT)
                setRequestProperty("Accept", "*/*")
                setRequestProperty("Connection", "close")
            }
            val code = connection.responseCode
            val contentType = connection.contentType.orEmpty()
            if (code !in 200..299) return Sample(code, ByteArray(0), 0, contentType)
            val buffer = ByteArray(limit)
            var total = 0
            connection.inputStream.use { input ->
                val initialTarget = minOf(limit, maxOf(config.sampleBytes.coerceIn(1, 65_536), 1024))
                while (total < initialTarget) {
                    val count = input.read(buffer, total, initialTarget - total)
                    if (count <= 0) break
                    total += count
                }
                if (allowPlaylistContinuation && total >= 7) {
                    val start = String(buffer, 0, minOf(total, 8), Charsets.UTF_8)
                    if (start.startsWith("#EXTM3U")) {
                        while (total < limit) {
                            val count = input.read(buffer, total, limit - total)
                            if (count <= 0) break
                            total += count
                        }
                    }
                }
            }
            return Sample(code, buffer, total, contentType)
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun resolveUrl(base: String, reference: String): String? {
        val resolved = runCatching { URL(URL(base), reference).toExternalForm() }.getOrNull() ?: return null
        return resolved.takeIf(::isHttpStreamUrl)
    }

    private fun elapsedMillis(startedNanos: Long): Long =
        ((System.nanoTime() - startedNanos) / 1_000_000L).coerceAtLeast(0L)
}

/**
 * Tests every channel with bounded concurrency. Results keep the original channel order and list size.
 * Failed/slow channels are reported, never removed. Transient failures are retried.
 * WORKING/SLOW require BOTH successful connection and a verified playable payload.
 */
object SmartChannelValidator {
    suspend fun validate(
        channels: List<M3uChannel>,
        config: ChannelTestConfig = ChannelTestConfig(),
        probe: ChannelProbe = SmartHttpChannelProbe,
        resolveUrl: (suspend (M3uChannel) -> String?)? = null,
        onProgress: (tested: Int, total: Int, report: ChannelTestReport) -> Unit = { _, _, _ -> }
    ): List<ChannelTestReport> {
        if (channels.isEmpty()) return emptyList()
        val safeConfig = config.copy(
            maxConcurrency = config.maxConcurrency.coerceAtLeast(1),
            maxRetries = config.maxRetries.coerceAtLeast(0),
            sampleBytes = config.sampleBytes.coerceIn(1, 65_536),
            maxChannels = config.maxChannels.coerceAtLeast(0)
        )
        val testable = channels.take(safeConfig.maxChannels)
        val skipped = channels.drop(testable.size)
        val gate = Semaphore(safeConfig.maxConcurrency)
        val completions = java.util.concurrent.atomic.AtomicInteger(0)
        val progressGate = Any()
        val total = channels.size

        val results = ArrayList<ChannelTestReport>(total)
        // Process in bounded batches so huge catalogues never create tens of thousands of coroutines at once.
        val batchSize = safeConfig.maxConcurrency * 4
        var index = 0
        while (index < testable.size) {
            val end = minOf(index + batchSize, testable.size)
            val batch = testable.subList(index, end)
            val reports = coroutineScope {
                batch.map { channel ->
                    async {
                        gate.withPermit {
                            testChannel(channel, safeConfig, probe, resolveUrl)
                        }
                    }
                }.awaitAll()
            }
            reports.forEach { report ->
                results += report
                val done = completions.incrementAndGet()
                synchronized(progressGate) { onProgress(done, total, report) }
            }
            index = end
        }
        skipped.forEach { channel ->
            results += ChannelTestReport(
                channel = channel,
                category = detectChannelCategory(channel),
                health = ChannelHealth.UNVERIFIED,
                reason = "Non testée : limite de l'échantillon (${safeConfig.maxChannels} chaînes).",
                connected = false,
                playbackVerified = false,
                resolvedUrl = null
            )
        }
        return results
    }

    private suspend fun testChannel(
        channel: M3uChannel,
        config: ChannelTestConfig,
        probe: ChannelProbe,
        resolveUrl: (suspend (M3uChannel) -> String?)?
    ): ChannelTestReport {
        val category = detectChannelCategory(channel)
        val maxAttempts = config.maxRetries + 1
        var attempts = 0
        var playableUrl: String? = null
        var outcome = ChannelProbeOutcome(healthy = false, unverified = true, reason = "Lien non testable.")
        while (attempts < maxAttempts) {
            attempts++
            var resolvedUrl: String? = null
            var resolutionError: Throwable? = null
            try {
                resolvedUrl = if (resolveUrl != null) resolveUrl(channel) else channel.streamUrl.trim()
                if (isHttpStreamUrl(resolvedUrl.orEmpty())) playableUrl = resolvedUrl
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                resolutionError = error
            }
            outcome = when {
                resolutionError != null -> classifyProbeException(resolutionError, config)
                resolvedUrl.isNullOrBlank() || !isHttpStreamUrl(resolvedUrl.orEmpty()) ->
                    ChannelProbeOutcome(
                        healthy = false,
                        unverified = true,
                        reason = "Lien non résolu ou protocole non testable directement (${channel.streamUrl.substringBefore("://").ifBlank { "inconnu" }}).",
                        connected = false,
                        playbackVerified = false
                    )
                else -> try {
                    probe.test(resolvedUrl, config)
                } catch (error: Throwable) {
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    classifyProbeException(error, config)
                }
            }
            if (!outcome.unverified && outcome.transient && attempts < maxAttempts) {
                delay(config.retryDelayMs.coerceAtLeast(0L) * attempts)
                continue
            }
            break
        }
        val health = when {
            outcome.unverified -> ChannelHealth.UNVERIFIED
            !outcome.connected -> ChannelHealth.FAILED
            !outcome.playbackVerified -> ChannelHealth.FAILED
            outcome.slow -> ChannelHealth.SLOW
            else -> ChannelHealth.WORKING
        }
        return ChannelTestReport(
            channel = channel,
            category = category,
            health = health,
            httpCode = outcome.httpCode,
            attempts = attempts,
            elapsedMs = outcome.elapsedMs,
            reason = outcome.reason,
            connected = outcome.connected,
            playbackVerified = outcome.playbackVerified,
            resolvedUrl = playableUrl
        )
    }

    fun summarize(reports: List<ChannelTestReport>): ChannelTestSummary = ChannelTestSummary(
        total = reports.size,
        working = reports.count { it.health == ChannelHealth.WORKING },
        slow = reports.count { it.health == ChannelHealth.SLOW },
        failed = reports.count { it.health == ChannelHealth.FAILED },
        unverified = reports.count { it.health == ChannelHealth.UNVERIFIED }
    )
}
