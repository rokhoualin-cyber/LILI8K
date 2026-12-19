package com.lili8k.app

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val SmartBlue = Color(0xFF4B8DFF)
private val SmartSurface = Color(0xFF101D32)
private val SmartText = Color(0xFFF1F5FA)
private val SmartMuted = Color(0xFFB8C4D4)

@Composable
fun LiliSmartAssistantScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    var recommendations by remember { mutableStateOf<List<SmartContent>>(emptyList()) }
    LaunchedEffect(context) {
        val catalog = withContext(Dispatchers.IO) {
            val films = runCatching { loadHomeCatalog(context, "FILMS") }.getOrDefault(emptyList())
                .map { SmartContent(it.streamUrl, it.name, category = it.group, tags = setOf("FILMS", it.group)) }
            val series = runCatching { loadHomeCatalog(context, "SERIES") }.getOrDefault(emptyList())
                .map { SmartContent(it.streamUrl, it.name, category = it.group, tags = setOf("SERIES", it.group)) }
            films + series
        }
        val history = context.getSharedPreferences("lili8k_playback_history", android.content.Context.MODE_PRIVATE).all
        val watched = catalog.filter { history.containsKey("position_${it.id.hashCode()}") }
        val taste = SmartTaste(
            preferredCategories = watched.map { it.category }.filter { it.isNotBlank() }.toSet(),
            preferredTags = watched.flatMap { it.tags }.toSet()
        )
        recommendations = LiliSmartEngine.recommend(
            catalog.map { item ->
                if (history.containsKey("position_${item.id.hashCode()}")) item.copy(watchedCount = 1) else item
            }, taste, 8
        )
    }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("Bonjour ! Je suis LILI AI. Posez une question sur vos abonnements, les chaînes, les films, les séries, la lecture ou les réglages.") }
    var intent by remember { mutableStateOf<SmartIntent?>(null) }
    var diagnostic by remember { mutableStateOf<SmartDiagnostic?>(null) }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Color(0xFF07101F)).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row {
            Text("‹  RETOUR", color = SmartBlue, modifier = Modifier.clickable { onBack() }.padding(end = 18.dp))
            Text("LILI AI", color = SmartText, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Text("ASSISTANT INTELLIGENT • MODE LOCAL", color = SmartBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                            else -> null
                        }
                        if (destination != null) {
                            Button(onClick = { onNavigate(destination) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                                Text(when (destination) {
                                    "SETTINGS" -> "OUVRIR LES ABONNEMENTS ET RÉGLAGES"
                                    "LIVE TV" -> "OUVRIR LIVE TV"
                                    "FILMS" -> "OUVRIR LES FILMS"
                                    else -> "OUVRIR LES SÉRIES"
                                })
                            }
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
                                modifier = Modifier.fillMaxWidth().clickable { onNavigate(target) }.padding(vertical = 6.dp))
                        }
                    }
                }
                item {
                    Text("EXEMPLES", color = SmartBlue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    listOf("Pourquoi mon abonnement ne se connecte pas ?", "Je cherche des films d'action", "Montre-moi les chaînes sportives", "Le lecteur coupe pendant la lecture", "Ouvre les paramètres", "Reprendre ma série").forEach { sample ->
                        Text("• $sample", color = SmartMuted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().clickable { prompt = sample }.padding(vertical = 5.dp))
                    }
                }
            }
        }
        OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Écrivez à LILI AI") }, maxLines = 3)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = {
                val parsed = LiliSmartEngine.understand(prompt)
                intent = parsed
                diagnostic = null
                answer = when (parsed.area) {
                    SmartArea.SUBSCRIPTIONS -> "Je peux vous aider à diagnostiquer un abonnement. Ne partagez jamais votre mot de passe ici. Ouvrez Réglages & abonnements pour vérifier le compte. Saisissez le code HTTP ou le message d'erreur pour obtenir une explication."
                    SmartArea.LIVE_TV -> "Je détecte une demande liée aux chaînes en direct. Ouvrez LIVE TV pour parcourir les chaînes chargées depuis vos sources."
                    SmartArea.FILMS -> "Je détecte une recherche de films. Ouvrez FILMS pour consulter le catalogue de vos sources."
                    SmartArea.SERIES -> "Je détecte une recherche de séries et d'épisodes. Ouvrez SÉRIES pour consulter le catalogue."
                    SmartArea.PLAYER -> "Pour un problème de lecture, indiquez le code HTTP ou le message exact. Je peux distinguer une erreur serveur, réseau, DNS, TLS ou limitation temporaire."
                    SmartArea.SETTINGS -> "Les paramètres et la gestion des abonnements sont accessibles dans Réglages. Je peux expliquer les diagnostics sans modifier vos réglages."
                    SmartArea.CONTINUE -> "La reprise dépend de la progression enregistrée par le lecteur. Ouvrez SÉRIES ou FILMS et utilisez la liste de reprise si elle est disponible."
                    SmartArea.SEARCH -> "Je traite cela comme une recherche générale. Ajoutez le nom d'un film, d'une série, d'une chaîne ou le problème rencontré."
                    SmartArea.UNKNOWN -> "Je n'ai pas encore compris la demande. Essayez une phrase plus précise, en arabe, français ou anglais."
                }
                prompt = ""
            }, modifier = Modifier.weight(1f)) { Text("Analyser") }
            Button(onClick = {
                val code = Regex("\\b(401|403|404|407|408|425|429|500|502|503|504)\\b").find(prompt)?.value?.toIntOrNull()
                diagnostic = LiliSmartEngine.diagnoseNetworkError(code, prompt)
                intent = SmartIntent(SmartArea.SUBSCRIPTIONS, prompt, LiliSmartEngine.normalize(prompt), prompt, 0.9f)
                answer = "Analyse du problème de connexion :"
                prompt = ""
            }, modifier = Modifier.weight(1f)) { Text("Diagnostiquer") }
        }
    }
}
