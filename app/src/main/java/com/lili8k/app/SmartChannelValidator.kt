package com.lili8k.app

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
    val healthy: Boolean,
    val slow: Boolean = false,
    val unverified: Boolean = false,
    val httpCode: Int? = null,
    val elapsedMs: Long = 0L,
    val reason: String = "",
    val transient: Boolean = false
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
    val reason: String = ""
)

data class ChannelTestSummary(
    val total: Int,
    val working: Int,
    val slow: Int,
    val failed: Int,
    val unverified: Int
)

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

/**
 * Probes only the beginning of a stream: HTTP status, first bytes, HLS header when applicable.
 * A streaming channel is never downloaded in full and receives no Range assumption.
 */
object SmartHttpChannelProbe : ChannelProbe {
    override suspend fun test(url: String, config: ChannelTestConfig): ChannelProbeOutcome = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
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
            if (code !in 200..299) {
                val transient = code == 408 || code == 425 || code == 429 || code in 500..599
                return@withContext ChannelProbeOutcome(
                    healthy = false,
                    httpCode = code,
                    elapsedMs = elapsedMillis(started),
                    reason = if (transient) "Erreur serveur temporaire HTTP $code." else "Le serveur a refusé le flux (HTTP $code).",
                    transient = transient
                )
            }
            val limit = config.sampleBytes.coerceIn(1, 65_536)
            val buffer = ByteArray(limit)
            var total = 0
            var firstByteAt = 0L
            try {
                connection.inputStream.use { input ->
                    while (total < limit) {
                        val count = input.read(buffer, total, limit - total)
                        if (count <= 0) break
                        if (total == 0) firstByteAt = elapsedMillis(started)
                        total += count
                    }
                }
            } catch (_: SocketTimeoutException) {
                if (total == 0) {
                    return@withContext ChannelProbeOutcome(
                        healthy = false,
                        httpCode = code,
                        elapsedMs = elapsedMillis(started),
                        reason = "Le serveur a répondu mais aucun octet de flux n'est arrivé à temps.",
                        transient = true
                    )
                }
            }
            val elapsed = elapsedMillis(started)
            if (total == 0) {
                return@withContext ChannelProbeOutcome(
                    healthy = false,
                    httpCode = code,
                    elapsedMs = elapsed,
                    reason = "Flux vide : le serveur n'a envoyé aucune donnée.",
                    transient = true
                )
            }
            val sample = String(buffer, 0, total, Charsets.UTF_8)
            val path = runCatching { URL(url).path }.getOrDefault(url).lowercase()
            val looksLikeHls = path.endsWith(".m3u8") || sample.trimStart().startsWith("#EXTM3U")
            if (looksLikeHls && !sample.contains("#EXTM3U")) {
                return@withContext ChannelProbeOutcome(
                    healthy = false,
                    httpCode = code,
                    elapsedMs = elapsed,
                    reason = "Playlist HLS/M3U8 invalide : en-tête #EXTM3U absent.",
                    transient = false
                )
            }
            val slow = (if (firstByteAt > 0L) firstByteAt else elapsed) > config.slowThresholdMs
            ChannelProbeOutcome(
                healthy = true,
                slow = slow,
                unverified = false,
                httpCode = code,
                elapsedMs = elapsed,
                reason = if (slow) "Flux lent : premiers octets reçus après le seuil." else "",
                transient = false
            )
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            classifyProbeException(error, config)
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun elapsedMillis(startedNanos: Long): Long =
        ((System.nanoTime() - startedNanos) / 1_000_000L).coerceAtLeast(0L)
}

/**
 * Tests every channel with bounded concurrency. Results keep the original channel order and list size.
 * Failed channels are reported, never removed. Transient failures are retried.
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
        // Launch in moderately sized batches so a huge catalogue never creates tens of thousands of coroutines at once.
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
                reason = "Non testée : limite de l'échantillon (${safeConfig.maxChannels} chaînes)."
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
        var outcome = ChannelProbeOutcome(healthy = false, unverified = true, reason = "Lien non testable.")
        while (attempts < maxAttempts) {
            attempts++
            var resolvedUrl: String? = null
            var resolutionError: Throwable? = null
            try {
                resolvedUrl = if (resolveUrl != null) resolveUrl(channel) else channel.streamUrl.trim()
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
                        reason = "Lien non résolu ou protocole non testable directement (${channel.streamUrl.substringBefore("://").ifBlank { "inconnu" }})."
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
            !outcome.healthy -> ChannelHealth.FAILED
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
            reason = outcome.reason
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
