package com.zizocinema.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val SmartBlue = ZizoColors.ChampagneGold
private val SmartSurface = ZizoColors.GlassSurface
private val SmartText = ZizoColors.IvoryText
private val SmartMuted = ZizoColors.SilverText

@Composable
fun ZizoSmartAssistantScreen(onBack: () -> Unit, onNavigate: (String, String?) -> Unit, onOpenDiagnostics: () -> Unit = {}) {
    val context = LocalContext.current
    var recommendations by remember { mutableStateOf<List<SmartContent>>(emptyList()) }
    var localCatalog by remember { mutableStateOf<List<SmartContent>>(emptyList()) }
    var searchResults by remember { mutableStateOf<List<SmartContent>>(emptyList()) }
    LaunchedEffect(context) {
        val catalog = withContext(Dispatchers.IO) {
            val films = runCatching { loadHomeCatalog(context, "FILMS") }.getOrDefault(emptyList())
                .map { SmartContent(it.streamUrl, it.name, category = it.group, tags = setOf("FILMS", it.group)) }
            val series = runCatching { loadHomeCatalog(context, "SERIES") }.getOrDefault(emptyList())
                .map { SmartContent(it.streamUrl, it.name, category = it.group, tags = setOf("SERIES", it.group)) }
            films + series
        }
        localCatalog = catalog
        val history = context.getSharedPreferences("zizo_playback_history", android.content.Context.MODE_PRIVATE).all
        val watched = catalog.filter { item ->
            history.containsKey(playbackPositionStorageKey(item.id)) ||
                history.containsKey("position_${item.id.hashCode()}")
        }
        val taste = SmartTaste(
            preferredCategories = watched.map { it.category }.filter { it.isNotBlank() }.toSet(),
            preferredTags = watched.flatMap { it.tags }.toSet()
        )
        recommendations = ZizoSmartEngine.recommend(
            catalog.map { item ->
                if (history.containsKey(playbackPositionStorageKey(item.id)) ||
                    history.containsKey("position_${item.id.hashCode()}")) item.copy(watchedCount = 1) else item
            }, taste, 8
        )
    }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("السلام عليكم ! أنا Zizo AI. نقدر نعاونك في الاشتراكات، القنوات، الأفلام، الرياضة، الأطفال، الإسلام، ومشاكل التشغيل. Je comprends aussi le français et l'anglais. Le traitement est local et vos données restent sur l'appareil.") }
    var intent by remember { mutableStateOf<SmartIntent?>(null) }
    var diagnostic by remember { mutableStateOf<SmartDiagnostic?>(null) }
    BackHandler(onBack = onBack)
    ZizoBackdrop(drawableRes = R.drawable.img_bg_3d_nebula, imageAlpha = 0.42f) {
    Column(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ZizoBackPill(onClick = onBack)
            ZizoScreenTitle(
                eyebrow = "ASSISTANT INTELLIGENT · AR / FR / EN · MODE LOCAL",
                title = "Zizo AI",
                subtitle = "Posez une question sur vos abonnements, chaînes, films, séries ou la lecture.",
                accent = SmartBlue,
                modifier = Modifier.weight(1f)
            )
        }
        Button(
            onClick = onOpenDiagnostics,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ZizoColors.ChampagneGold, contentColor = ZizoColors.Obsidian),
            shape = RoundedCornerShape(50)
        ) {
            Text("DIAGNOSTIC DES ABONNEMENTS ET TEST DE TOUTES LES CHAÎNES", fontFamily = ZizoFonts.Display, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Surface(color = SmartSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(answer, color = SmartText, fontSize = 15.sp)
                    intent?.let {
                        Text("Rubrique détectée : ${it.area} • confiance ${(it.confidence * 100).toInt()}%", color = SmartBlue, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                        if (it.query.isNotBlank()) Text("Sujet : ${it.query}", color = SmartMuted, fontSize = 12.sp)
                    }
                    diagnostic?.let {
                        Text(it.title, color = SmartBlue, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                        Text(it.explanation, color = SmartText, modifier = Modifier.padding(top = 5.dp))
                        Text("Action conseillée : ${it.suggestedAction}", color = SmartMuted, modifier = Modifier.padding(top = 5.dp))
                    }
                    intent?.let { parsed ->
                        val destination = when (parsed.area) {
                            SmartArea.SUBSCRIPTIONS, SmartArea.SETTINGS -> "SETTINGS"
                            SmartArea.LIVE_TV, SmartArea.PLAYER -> "LIVE TV"
                            SmartArea.FILMS -> "FILMS"
                            SmartArea.SERIES, SmartArea.CONTINUE -> "SERIES"
                            SmartArea.SPORT -> "SPORT"
                            SmartArea.KIDS -> "KIDS"
                            SmartArea.ISLAM -> "ISLAM"
                            SmartArea.WORLD -> "WORLD"
                            SmartArea.CULTURE -> "CULTURE"
                            else -> null
                        }
                        if (destination != null) {
                            Button(onClick = { onNavigate(destination, null) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                                Text(when (destination) {
                                    "SETTINGS" -> "OUVRIR LES ABONNEMENTS ET RÉGLAGES"
                                    "LIVE TV" -> "OUVRIR LIVE TV"
                                    "FILMS" -> "OUVRIR LES FILMS"
                                    "SPORT" -> "OUVRIR ZIZO SPORT"
                                    "KIDS" -> "OUVRIR L'ESPACE ENFANTS"
                                    "ISLAM" -> "OUVRIR ZIZO ISLAMIC"
                                    "WORLD" -> "OUVRIR ZIZO WORLD"
                                    "CULTURE" -> "OUVRIR CULTURE"
                                    else -> "OUVRIR LES SÉRIES"
                                })
                            }
                        }
                    }
                }
                if (searchResults.isNotEmpty()) {
                    item {
                        Text("RÉSULTATS DU CATALOGUE LOCAL", color = SmartBlue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        searchResults.forEach { result ->
                            val target = if ("SERIES" in result.tags) "SERIES" else "FILMS"
                            Text("⌕  ${result.title}  •  ${result.category}", color = SmartText, fontSize = 13.sp,
                                modifier = Modifier.fillMaxWidth().clickable { onNavigate(target, result.title) }.padding(vertical = 7.dp))
                        }
                    }
                }
                if (recommendations.isNotEmpty()) {
                    item {
                        Text("RECOMMANDATIONS INTELLIGENTES", color = SmartBlue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("Suggestions calculées localement à partir de vos reprises de lecture et des catégories regardées.", color = SmartMuted, fontSize = 11.sp)
                        recommendations.forEach { item ->
                            val target = if ("SERIES" in item.tags) "SERIES" else "FILMS"
                            Text("▶  ${item.title}  •  ${item.category}", color = SmartText, fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth().clickable { onNavigate(target, item.title) }.padding(vertical = 6.dp))
                        }
                    }
                }
                item {
                    Text("EXEMPLES", color = SmartBlue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    listOf("عندي مشكل في الاشتراك", "وريني قنوات الرياضة", "افتح قسم الأطفال", "أريد القرآن والصلاة", "Je cherche des films d'action", "Le lecteur coupe pendant la lecture", "Ouvre les paramètres", "Reprendre ma série").forEach { sample ->
                        Text("• $sample", color = SmartMuted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().clickable { prompt = sample }.padding(vertical = 5.dp))
                    }
                }
            }
        }
        OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Écrivez à Zizo AI") }, maxLines = 3)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = {
                val parsed = ZizoSmartEngine.understand(prompt)
                intent = parsed
                diagnostic = null
                val catalogQuery = when (parsed.area) {
                    SmartArea.FILMS, SmartArea.SERIES -> parsed.normalizedText
                        .replace(Regex("\\b(je cherche|cherche|je veux|trouve|recherche|films?|movies?|cinema|series?|séries?|des|de|d|un|une|le|la|les|the|a|for|افلام|مسلسلات|فيلم|مسلسل|نحب|اريد)\\b"), " ")
                        .replace(Regex("\\s+"), " ").trim()
                    SmartArea.SEARCH -> parsed.query.ifBlank { parsed.normalizedText }
                    else -> ""
                }
                val scopedCatalog = when (parsed.area) {
                    SmartArea.FILMS -> localCatalog.filter { "FILMS" in it.tags }
                    SmartArea.SERIES -> localCatalog.filter { "SERIES" in it.tags }
                    else -> localCatalog
                }
                searchResults = if (catalogQuery.isNotBlank() &&
                    parsed.area in setOf(SmartArea.SEARCH, SmartArea.FILMS, SmartArea.SERIES)) {
                    ZizoSmartEngine.searchCatalog(scopedCatalog, catalogQuery, 20)
                } else emptyList()
                answer = if (searchResults.isNotEmpty()) {
                    "J'ai trouvé ${searchResults.size} résultat(s) dans le catalogue local. Choisissez un titre pour ouvrir sa rubrique."
                } else when (parsed.area) {
                    SmartArea.SUBSCRIPTIONS -> "Je peux vous aider à diagnostiquer un abonnement. Ne partagez jamais votre mot de passe ici. Ouvrez Réglages & abonnements pour vérifier le compte. Saisissez le code HTTP ou le message d'erreur pour obtenir une explication."
                    SmartArea.LIVE_TV -> "Je détecte une demande liée aux chaînes en direct. Ouvrez LIVE TV pour parcourir les chaînes chargées depuis vos sources."
                    SmartArea.FILMS -> "Je détecte une recherche de films. Ouvrez FILMS pour consulter le catalogue de vos sources."
                    SmartArea.SERIES -> "Je détecte une recherche de séries et d'épisodes. Ouvrez SÉRIES pour consulter le catalogue."
                    SmartArea.PLAYER -> "Pour un problème de lecture, indiquez le code HTTP ou le message exact. Je peux distinguer une erreur serveur, réseau, DNS, TLS ou limitation temporaire."
                    SmartArea.SETTINGS -> "Les paramètres et la gestion des abonnements sont accessibles dans Réglages. Je peux expliquer les diagnostics sans modifier vos réglages."
                    SmartArea.CONTINUE -> "La reprise dépend de la progression enregistrée par le lecteur. Ouvrez SÉRIES ou FILMS et utilisez la liste de reprise si elle est disponible."
                    SmartArea.SPORT -> "Je vous dirige vers ZIZO SPORT : retrouvez les rubriques sportives et les contenus disponibles dans vos sources."
                    SmartArea.KIDS -> "Je vous dirige vers l'espace ENFANTS. Le filtrage parental reste appliqué aux contenus affichés."
                    SmartArea.ISLAM -> "Je vous dirige vers ZIZO ISLAMIC : Coran, horaires et contenus religieux disponibles dans l'application."
                    SmartArea.WORLD -> "Je vous dirige vers ZIZO WORLD pour découvrir les chaînes ouvertes et les contenus du monde."
                    SmartArea.CULTURE -> "Je vous dirige vers l'espace Culture pour les livres, la musique, les actualités et les quiz."
                    SmartArea.SEARCH -> "Je traite cela comme une recherche générale. Ajoutez le nom d'un film, d'une série, d'une chaîne ou le problème rencontré."
                    SmartArea.UNKNOWN -> "Je n'ai pas encore compris la demande. Essayez une phrase plus précise, en arabe, français ou anglais."
                }
                prompt = ""
            }, modifier = Modifier.weight(1f)) { Text("Analyser") }
            Button(onClick = {
                val code = Regex("\\b(401|403|404|407|408|425|429|500|502|503|504)\\b").find(prompt)?.value?.toIntOrNull()
                diagnostic = ZizoSmartEngine.diagnoseNetworkError(code, prompt)
                intent = SmartIntent(SmartArea.SUBSCRIPTIONS, prompt, ZizoSmartEngine.normalize(prompt), prompt, 0.9f)
                answer = "Analyse du problème de connexion :"
                prompt = ""
            }, modifier = Modifier.weight(1f)) { Text("Diagnostiquer") }
        }
    }
    }
}
