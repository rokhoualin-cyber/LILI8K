package com.lili8k.app

import java.text.Normalizer
import java.util.Locale

enum class SmartArea { SUBSCRIPTIONS, LIVE_TV, FILMS, SERIES, PLAYER, SETTINGS, CONTINUE, SPORT, KIDS, ISLAM, WORLD, CULTURE, SEARCH, UNKNOWN }
data class SmartIntent(val area: SmartArea, val originalText: String, val normalizedText: String, val query: String, val confidence: Float)
data class SmartContent(val id: String, val title: String, val description: String = "", val category: String = "", val language: String = "", val tags: Set<String> = emptySet(), val watchedCount: Int = 0, val completed: Boolean = false, val lastWatchedAtMillis: Long = 0L)
data class SmartTaste(val preferredCategories: Set<String> = emptySet(), val preferredLanguages: Set<String> = emptySet(), val preferredTags: Set<String> = emptySet(), val excludedIds: Set<String> = emptySet())
data class SmartDiagnostic(val title: String, val explanation: String, val suggestedAction: String, val retryable: Boolean)

/** Offline-first intelligence. No viewing history or subscription credentials are transmitted. */
object LiliSmartEngine {
    private val phrases = listOf(
        SmartArea.SUBSCRIPTIONS to listOf("subscription", "subscriptions", "iptv account", "abonnement", "abonnements", "اشتراك", "الاشتراكات", "حساب iptv", "مشكل الاشتراك", "مشكلة الاشتراك"),
        SmartArea.LIVE_TV to listOf("live tv", "live channels", "tv channels", "chaines", "chaînes", "القنوات", "قنوات", "تلفزيون مباشر", "بث مباشر"),
        SmartArea.FILMS to listOf("film", "films", "movie", "movies", "cinema", "cinéma", "افلام", "أفلام", "فيلم"),
        SmartArea.SERIES to listOf("series", "séries", "serie", "مسلسلات", "مسلسل", "الحلقات"),
        SmartArea.PLAYER to listOf("player", "playback", "buffering", "stream error", "lecteur", "lecture", "التشغيل", "المشغل", "المشغّل", "التقطيع", "يقطع", "ما يخدمش"),
        SmartArea.SETTINGS to listOf("settings", "setting", "parametres", "paramètres", "réglages", "الاعدادات", "الإعدادات", "الضبط"),
        SmartArea.CONTINUE to listOf("continue watching", "resume", "keep watching", "reprendre", "continuer", "واصل المشاهدة", "كمل المشاهدة", "أكمل المشاهدة"),
        SmartArea.SPORT to listOf("sports", "sport", "football", "match", "رياضة", "الرياضة", "ماتش", "مباراة", "كرة القدم", "كورة"),
        SmartArea.KIDS to listOf("kids", "children", "cartoons", "dessins animés", "enfants", "اطفال", "أطفال", "كرتون", "رسوم متحركة"),
        SmartArea.ISLAM to listOf("islam", "quran", "coran", "prayer", "adhan", "islamic", "اسلام", "إسلام", "قران", "قرآن", "الصلاة", "الأذان"),
        SmartArea.WORLD to listOf("world", "discovery", "documentary channels", "découverte", "عالم", "العالم", "قنوات مفتوحة", "قنوات مجانية"),
        SmartArea.CULTURE to listOf("culture", "books", "music", "news", "quiz", "ثقافة", "كتب", "موسيقى", "اخبار", "أخبار", "ألعاب", "العاب")
    )
    fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي')
        .lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().replace(Regex("\\s+"), " ")

    fun understand(text: String): SmartIntent {
        val normalized = normalize(text)
        if (normalized.isBlank()) return SmartIntent(SmartArea.UNKNOWN, text, normalized, "", 0f)
        val tokens = normalized.split(' ').toSet()
        val ranked = phrases.mapNotNull { (area, terms) ->
            val score = terms.map { normalize(it) }.maxOfOrNull { term ->
                when { normalized.contains(term) -> 1f + term.length / 100f; term.split(' ').any { it in tokens } -> 0.45f; else -> 0f }
            } ?: 0f
            if (score > 0f) area to score else null
        }.sortedByDescending { it.second }
        val best = ranked.firstOrNull()
        val area = best?.first ?: SmartArea.SEARCH
        val confidence = when { best == null -> 0.35f; best.second >= 1f -> 0.95f; else -> 0.55f }
        val matched = phrases.firstOrNull { it.first == area }?.second?.map(::normalize)?.firstOrNull { normalized.contains(it) }.orEmpty()
        return SmartIntent(area, text, normalized, normalized.replace(matched, "").trim(), confidence)
    }

    /** Searches the locally loaded catalog by title and ranks exact/prefix/token matches. */
    fun searchCatalog(items: List<SmartContent>, query: String, limit: Int = 30): List<SmartContent> {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isBlank() || limit <= 0) return emptyList()
        val queryTokens = normalizedQuery.split(' ').filter { it.isNotBlank() }.toSet()
        return items.asSequence().distinctBy { it.id }.mapNotNull { item ->
            val title = normalize(item.title)
            val description = normalize(item.description)
            val titleTokens = title.split(' ').filter { it.isNotBlank() }.toSet()
            val matchedTokens = queryTokens.intersect(titleTokens).size
            val score = when {
                title == normalizedQuery -> 100
                title.startsWith(normalizedQuery) -> 80
                title.contains(normalizedQuery) -> 65
                matchedTokens == queryTokens.size -> 50 + matchedTokens
                matchedTokens > 0 -> 20 + matchedTokens
                description.contains(normalizedQuery) -> 10
                else -> 0
            }
            if (score == 0) null else item to score
        }.sortedWith(compareByDescending<Pair<SmartContent, Int>> { it.second }.thenBy { normalize(it.first.title) })
            .take(limit).map { it.first }.toList()
    }
    fun recommend(items: List<SmartContent>, taste: SmartTaste, limit: Int = 20): List<SmartContent> {
        if (limit <= 0) return emptyList()
        val categories = taste.preferredCategories.map(::normalize).toSet()
        val languages = taste.preferredLanguages.map(::normalize).toSet()
        val preferredTags = taste.preferredTags.map(::normalize).toSet()
        return items.asSequence().filter { it.id !in taste.excludedIds && !it.completed }.distinctBy { it.id }
            .map { item ->
                val score = (if (normalize(item.category) in categories) 5 else 0) +
                    (if (normalize(item.language) in languages) 3 else 0) +
                    (item.tags.map(::normalize).toSet() intersect preferredTags).size * 2 +
                    (if (item.watchedCount > 0) 1 else 0)
                item to score
            }.sortedWith(compareByDescending<Pair<SmartContent, Int>> { it.second }.thenByDescending { it.first.lastWatchedAtMillis })
            .take(limit).map { it.first }.toList()
    }

    fun diagnoseNetworkError(code: Int? = null, message: String = ""): SmartDiagnostic {
        val lower = message.lowercase(Locale.ROOT)
        return when {
            code == 401 || code == 403 -> SmartDiagnostic("Accès refusé", "Le serveur a refusé la demande. Vérifiez les identifiants, les droits du compte et l'URL du portail.", "Revérifier les informations du compte puis réessayer.", false)
            code == 407 -> SmartDiagnostic("Authentification proxy requise", "Le réseau intermédiaire demande une authentification proxy. Ce refus ne confirme pas l'expiration de l'abonnement.", "Vérifier les paramètres proxy ou essayer un autre réseau.", false)
            code == 404 -> SmartDiagnostic("Adresse introuvable", "Le chemin demandé n'existe pas sur le serveur ou l'adresse du portail est incomplète.", "Vérifier l'adresse du serveur et le chemin de la playlist.", false)
            code == 408 -> SmartDiagnostic("Délai HTTP dépassé", "Le serveur ou un intermédiaire n'a pas répondu dans le délai prévu.", "Vérifier le réseau puis réessayer avec un délai plus long.", true)
            code == 425 -> SmartDiagnostic("Demande temporairement trop précoce", "Le serveur demande de patienter avant de traiter cette requête.", "Attendre quelques instants puis réessayer.", true)
            code == 429 -> SmartDiagnostic("Trop de demandes", "Le serveur limite temporairement les connexions.", "Attendre un peu puis réessayer avec moins de requêtes simultanées.", true)
            code == 500 || code == 502 || code == 503 || code == 504 -> SmartDiagnostic("Serveur momentanément indisponible", "Le serveur distant rencontre une erreur (${code}). Cela ne prouve pas que l'abonnement est expiré.", "Réessayer plus tard et tester la connexion au portail.", true)
            lower.contains("unknownhost") || lower.contains("dns") || lower.contains("resolve host") -> SmartDiagnostic("Serveur introuvable", "Le nom de domaine ne peut pas être résolu. Vérifiez Internet, le DNS et le nom d'hôte.", "Tester un autre réseau ou un DNS fonctionnel, puis réessayer.", true)
            lower.contains("timeout") || lower.contains("timed out") -> SmartDiagnostic("Délai de connexion dépassé", "Le serveur n'a pas répondu à temps ou le réseau est instable.", "Réessayer, vérifier le réseau et éviter les tests simultanés.", true)
            lower.contains("ssl") || lower.contains("tls") || lower.contains("certificate") -> SmartDiagnostic("Problème de connexion sécurisée", "La négociation TLS ou le certificat du serveur a échoué.", "Vérifier la date de l'appareil et l'adresse HTTPS du fournisseur.", false)
            else -> SmartDiagnostic("Erreur de connexion", "La demande a échoué. Message technique : $message", "Vérifier l'adresse, le réseau et les informations du compte.", true)
        }
    }

    /** Expiry metadata never blocks saving; only an explicit provider authentication rejection does. */
    @Suppress("UNUSED_PARAMETER")
    fun subscriptionExpiryIsBlocking(expiryTimestamp: Long?): Boolean = false
}
