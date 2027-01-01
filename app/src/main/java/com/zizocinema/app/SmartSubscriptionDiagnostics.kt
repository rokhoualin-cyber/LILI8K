package com.zizocinema.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SmartSubscriptionCatalog(
    val channels: List<M3uChannel>,
    val liveCount: Int,
    val movieCount: Int,
    val seriesCount: Int,
    val warnings: List<String> = emptyList()
) {
    fun categoryOf(channel: M3uChannel): ChannelCategory = detectChannelCategory(channel)
}

/**
 * Loads every section of a saved subscription without dropping entries.
 * A failure in one optional section keeps the other sections and reports a warning.
 */
internal object SmartSubscriptionCatalogLoader {
    suspend fun load(item: SavedSubscription): SmartSubscriptionCatalog = withContext(Dispatchers.IO) {
        when (item.type.trim().uppercase()) {
            "XTREAM" -> loadXtream(item)
            "STALKER" -> loadStalker(item)
            "M3U", "M3U8" -> loadM3u(item)
            else -> throw IllegalArgumentException("Type d'abonnement non pris en charge : ${item.type}")
        }
    }

    private fun build(channels: List<M3uChannel>, warnings: List<String>): SmartSubscriptionCatalog {
        val distinct = channels.distinct()
        val movies = distinct.count { detectChannelCategory(it) == ChannelCategory.MOVIES }
        val series = distinct.count { detectChannelCategory(it) == ChannelCategory.SERIES }
        val live = (distinct.size - movies - series).coerceAtLeast(0)
        return SmartSubscriptionCatalog(distinct, live, movies, series, warnings)
    }

    private fun loadM3u(item: SavedSubscription): SmartSubscriptionCatalog {
        val result = M3uImporter.downloadAndParse(item.server)
        val warnings = if (result.channels.isEmpty()) listOf("Playlist vide ou aucun flux exploitable.") else emptyList()
        return build(result.channels, warnings)
    }

    private fun loadXtream(item: SavedSubscription): SmartSubscriptionCatalog {
        val account = XtreamAccount(item.server, item.username, item.password)
        validateXtreamAccount(account)?.let { throw IllegalArgumentException(it) }
        val warnings = mutableListOf<String>()
        val channels = mutableListOf<M3uChannel>()
        val sections = listOf("LIVE TV", "FILMS", "SERIES")
        var successes = 0
        for (section in sections) {
            val loaded = runCatching { XtreamImporter.load(account, section) }
            loaded.getOrNull()?.let { channels += it; successes++ }
            loaded.exceptionOrNull()?.let { error ->
                warnings += "Section $section indisponible : ${friendlyMessage(error)}"
            }
        }
        if (successes == 0) throw IllegalStateException(warnings.joinToString(" "))
        return build(channels, warnings)
    }

    private fun loadStalker(item: SavedSubscription): SmartSubscriptionCatalog {
        val account = StalkerAccount(item.server, item.mac)
        validateStalkerAccount(account)?.let { throw IllegalArgumentException(it) }
        val warnings = mutableListOf<String>()
        val channels = mutableListOf<M3uChannel>()
        var successes = 0
        val loaders = listOf<Pair<String, () -> List<M3uChannel>>>(
            "Chaînes Live" to { StalkerImporter.loadChannels(account) },
            "Films VOD" to { StalkerImporter.loadVodMovies(account) },
            "Séries" to { StalkerImporter.loadSeries(account) }
        )
        for ((label, loader) in loaders) {
            val loaded = runCatching { loader() }
            loaded.getOrNull()?.let { channels += it; successes++ }
            loaded.exceptionOrNull()?.let { error ->
                warnings += "$label indisponible : ${friendlyMessage(error)}"
            }
        }
        if (successes == 0) throw IllegalStateException(warnings.joinToString(" "))
        return build(channels, warnings)
    }

    internal fun friendlyMessage(error: Throwable): String {
        val message = error.message.orEmpty().lowercase()
        return when {
            message.contains("401") || message.contains("authent") || message.contains("identifiants") ||
                message.contains("mot de passe") || message.contains("password") || message.contains("unauthorized") ->
                "Authentification refusée : vérifiez le serveur, l'utilisateur et le mot de passe."
            message.contains("403") || message.contains("forbidden") || message.contains("waf") ->
                "Accès bloqué par le serveur ou son pare-feu (HTTP 403/WAF)."
            message.contains("503") || message.contains("service unavailable") ->
                "Serveur temporairement indisponible (HTTP 503)."
            message.contains("expir") ->
                "Abonnement signalé comme expiré par le fournisseur."
            message.contains("timeout") || message.contains("timed out") || message.contains("délai") ->
                "Délai dépassé : le serveur est lent ou injoignable."
            message.contains("unknown host") || message.contains("unable to resolve") || message.contains("dns") ->
                "DNS : nom de serveur introuvable."
            message.contains("ssl") || message.contains("tls") || message.contains("certificat") ->
                "Erreur TLS/certificat du serveur."
            message.contains("redirection") || message.contains("redirect") ->
                "Redirection refusée pour protéger les identifiants."
            message.contains("invalide") || message.contains("invalid") ->
                "Réponse ou playlist invalide."
            else -> error.message?.take(220)?.ifBlank { "Erreur réseau inattendue." } ?: "Erreur réseau inattendue."
        }
    }
}

/** Resolves stored stream schemes to a playable HTTP URL before probing. */
internal object SmartStreamLinkResolver {
    suspend fun resolve(item: SavedSubscription, channel: M3uChannel): String? = withContext(Dispatchers.IO) {
        val raw = channel.streamUrl.trim()
        if (isHttpStreamUrl(raw)) return@withContext raw
        when {
            raw.startsWith("xtream-series://") -> {
                val id = raw.removePrefix("xtream-series://")
                val account = XtreamAccount(item.server, item.username, item.password)
                XtreamImporter.loadEpisodes(account, id)
                    .map { it.streamUrl }
                    .firstOrNull(::isHttpStreamUrl)
            }
            raw.startsWith("xtream-replay://") -> {
                val id = raw.removePrefix("xtream-replay://")
                runCatching {
                    XtreamImporter.buildReplayUrl(XtreamAccount(item.server, item.username, item.password), id)
                }.getOrNull()?.takeIf(::isHttpStreamUrl)
            }
            raw.startsWith("stalker-channel://") -> runCatching {
                StalkerImporter.resolveStream(
                    StalkerAccount(item.server, item.mac),
                    raw.removePrefix("stalker-channel://")
                )
            }.getOrNull()?.takeIf(::isHttpStreamUrl)
            raw.startsWith("stalker-vod://") -> runCatching {
                StalkerImporter.resolveVodStream(
                    StalkerAccount(item.server, item.mac),
                    raw.removePrefix("stalker-vod://")
                )
            }.getOrNull()?.takeIf(::isHttpStreamUrl)
            raw.startsWith("stalker-series://") -> runCatching {
                StalkerImporter.resolveSeriesStream(
                    StalkerAccount(item.server, item.mac),
                    raw.removePrefix("stalker-series://")
                )
            }.getOrNull()?.takeIf(::isHttpStreamUrl)
            else -> null
        }
    }
}

data class SmartSubscriptionDiagnosis(
    val subscriptionName: String,
    val protocol: String,
    val connectionOk: Boolean,
    val authenticationOk: Boolean,
    val catalog: SmartSubscriptionCatalog?,
    val error: String? = null,
    val networkDiagnostic: SmartDiagnostic? = null
)

/** End-to-end subscription check: server/auth, all categories, then complete channel testing. */
internal object SmartSubscriptionDiagnostic {
    suspend fun diagnoseSubscription(item: SavedSubscription): SmartSubscriptionDiagnosis = withContext(Dispatchers.IO) {
        val protocol = item.type.trim().uppercase()
        try {
            when (protocol) {
                "XTREAM" -> {
                    val account = XtreamAccount(item.server, item.username, item.password)
                    validateXtreamAccount(account)?.let { throw IllegalArgumentException(it) }
                    XtreamImporter.testConnection(account)
                }
                "STALKER" -> {
                    val account = StalkerAccount(item.server, item.mac)
                    validateStalkerAccount(account)?.let { throw IllegalArgumentException(it) }
                    StalkerImporter.testConnection(account)
                }
                "M3U", "M3U8" -> {
                    if (!isHttpStreamUrl(item.server)) throw IllegalArgumentException("Adresse M3U/M3U8 invalide.")
                    M3uImporter.downloadAndParse(item.server)
                }
                else -> throw IllegalArgumentException("Type d'abonnement non pris en charge : ${item.type}")
            }
            val catalog = SmartSubscriptionCatalogLoader.load(item)
            SmartSubscriptionDiagnosis(item.name.ifBlank { item.server }, protocol, true, true, catalog)
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            val message = SmartSubscriptionCatalogLoader.friendlyMessage(error)
            SmartSubscriptionDiagnosis(
                subscriptionName = item.name.ifBlank { item.server },
                protocol = protocol,
                connectionOk = false,
                authenticationOk = !isAuthenticationFailure(error),
                catalog = null,
                error = message,
                networkDiagnostic = ZizoSmartEngine.diagnoseNetworkError(extractHttpCode(error), error.message.orEmpty())
            )
        }
    }

    suspend fun testChannels(
        item: SavedSubscription,
        channels: List<M3uChannel>,
        config: ChannelTestConfig = ChannelTestConfig(),
        probe: ChannelProbe = SmartHttpChannelProbe,
        resolve: (suspend (M3uChannel) -> String?)? = { channel -> SmartStreamLinkResolver.resolve(item, channel) },
        onProgress: (tested: Int, total: Int, report: ChannelTestReport) -> Unit = { _, _, _ -> }
    ): List<ChannelTestReport> = SmartChannelValidator.validate(channels, config, probe, resolve, onProgress)

    /** Takes a bounded sample from every non-empty category; fails only for real HTTP/auth problems. */
    suspend fun probeCategorySamples(
        item: SavedSubscription,
        catalog: SmartSubscriptionCatalog,
        perCategory: Int = 2,
        config: ChannelTestConfig = ChannelTestConfig(maxChannels = 6)
    ): List<ChannelTestReport> {
        val categories = listOf(ChannelCategory.LIVE, ChannelCategory.MOVIES, ChannelCategory.SERIES)
        val samples = categories.flatMap { category ->
            catalog.channels.filter { detectChannelCategory(it) == category }.take(perCategory.coerceAtLeast(0))
        }
        return testChannels(item, samples, config)
    }

    internal fun extractHttpCode(error: Throwable): Int? =
        Regex("\\b(400|401|403|404|407|408|409|410|425|429|500|502|503|504)\\b")
            .find(error.message.orEmpty())?.value?.toIntOrNull()

    internal fun isAuthenticationFailure(error: Throwable): Boolean {
        val message = error.message.orEmpty().lowercase()
        return message.contains("401") || message.contains("unauthorized") ||
            message.contains("authentification") || message.contains("identifiants") ||
            message.contains("mot de passe") || message.contains("password") ||
            message.contains("auth failed") || message.contains("authentication failed")
    }
}
