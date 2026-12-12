package com.lili8k.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.io.StringReader
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

private val HubBackground = Color(0xFF07101F)
private val HubAccent = Color(0xFF4B8DFF)
private val HubText = Color(0xFFF1F5FA)
private val HubMuted = Color(0xFFB8C4D4)

internal data class EntertainmentEntry(
    val title: String,
    val subtitle: String,
    val summary: String,
    val imageUrl: String?,
    val url: String,
    val previewUrl: String? = null
)

internal data class EntertainmentQuizQuestion(
    val question: String,
    val answers: List<String>,
    val correctAnswer: Int,
    val explanation: String
)

internal val entertainmentQuizQuestions = listOf(
    EntertainmentQuizQuestion("Quelle est la plus grande planète du système solaire ?", listOf("Mars", "Jupiter", "Vénus", "Mercure"), 1, "Jupiter est la plus grande planète du système solaire."),
    EntertainmentQuizQuestion("Quelle civilisation a construit les pyramides de Gizeh ?", listOf("Les Romains", "Les Mayas", "Les Égyptiens", "Les Grecs"), 2, "Les pyramides de Gizeh ont été construites dans l'Égypte antique."),
    EntertainmentQuizQuestion("Quel océan est le plus vaste ?", listOf("Atlantique", "Indien", "Arctique", "Pacifique"), 3, "L'océan Pacifique est le plus vaste."),
    EntertainmentQuizQuestion("Combien de côtés possède un hexagone ?", listOf("5", "6", "7", "8"), 1, "Un hexagone possède six côtés."),
    EntertainmentQuizQuestion("Quel gaz les plantes absorbent-elles principalement ?", listOf("Oxygène", "Azote", "Dioxyde de carbone", "Hélium"), 2, "Les plantes utilisent le dioxyde de carbone pendant la photosynthèse."),
    EntertainmentQuizQuestion("Quelle est la capitale du Japon ?", listOf("Kyoto", "Tokyo", "Osaka", "Nara"), 1, "Tokyo est la capitale du Japon."),
    EntertainmentQuizQuestion("Qui a peint La Joconde ?", listOf("Van Gogh", "Picasso", "Léonard de Vinci", "Monet"), 2, "La Joconde est une œuvre de Léonard de Vinci."),
    EntertainmentQuizQuestion("Quel est le symbole chimique de l'or ?", listOf("Ag", "Au", "Fe", "O"), 1, "Le symbole Au vient du latin aurum."),
    EntertainmentQuizQuestion("Sur quel continent se trouve le désert du Sahara ?", listOf("Asie", "Afrique", "Europe", "Amérique"), 1, "Le Sahara se trouve en Afrique du Nord."),
    EntertainmentQuizQuestion("Quel instrument mesure la température ?", listOf("Baromètre", "Thermomètre", "Altimètre", "Boussole"), 1, "Le thermomètre mesure la température."),
    EntertainmentQuizQuestion("Quelle est la planète la plus proche du Soleil ?", listOf("Vénus", "Mercure", "Terre", "Mars"), 1, "Mercure est la planète la plus proche du Soleil."),
    EntertainmentQuizQuestion("Quel est le plus haut sommet du monde ?", listOf("K2", "Mont Blanc", "Everest", "Kilimandjaro"), 2, "L'Everest est le plus haut sommet au-dessus du niveau de la mer."),
    EntertainmentQuizQuestion("Combien de minutes dure une heure ?", listOf("30", "45", "60", "90"), 2, "Une heure contient 60 minutes."),
    EntertainmentQuizQuestion("Quel pays a pour capitale Madrid ?", listOf("Portugal", "Espagne", "Italie", "Grèce"), 1, "Madrid est la capitale de l'Espagne."),
    EntertainmentQuizQuestion("Quel animal est le plus grand mammifère marin ?", listOf("Orque", "Dauphin", "Baleine bleue", "Phoque"), 2, "La baleine bleue est le plus grand animal connu."),
    EntertainmentQuizQuestion("Quelle partie de la plante absorbe principalement l'eau ?", listOf("Les fleurs", "Les racines", "Les feuilles", "Les fruits"), 1, "Les racines absorbent l'eau et les sels minéraux."),
    EntertainmentQuizQuestion("Quel est le résultat de 9 × 7 ?", listOf("56", "63", "72", "69"), 1, "Neuf multiplié par sept égale 63."),
    EntertainmentQuizQuestion("Dans quel pays se trouve la ville de Kyoto ?", listOf("Chine", "Japon", "Corée du Sud", "Thaïlande"), 1, "Kyoto est une ville japonaise."),
    EntertainmentQuizQuestion("Quel métal est représenté par le symbole Fe ?", listOf("Cuivre", "Fer", "Argent", "Or"), 1, "Fe est le symbole chimique du fer."),
    EntertainmentQuizQuestion("Quel est le plus petit nombre premier ?", listOf("0", "1", "2", "3"), 2, "Deux est le plus petit nombre premier."),
    EntertainmentQuizQuestion("Quel fleuve traverse l'Égypte ?", listOf("Amazone", "Nil", "Danube", "Gange"), 1, "Le Nil traverse l'Égypte du sud au nord."),
    EntertainmentQuizQuestion("Quelle langue parle-t-on principalement en Argentine ?", listOf("Portugais", "Espagnol", "Italien", "Français"), 1, "L'espagnol est la langue officielle de l'Argentine."),
    EntertainmentQuizQuestion("Combien de côtés a un octogone ?", listOf("Six", "Sept", "Huit", "Neuf"), 2, "Un octogone possède huit côtés."),
    EntertainmentQuizQuestion("Quel organe permet principalement de respirer ?", listOf("Le cœur", "Les poumons", "L'estomac", "Le foie"), 1, "Les poumons assurent les échanges gazeux."),
    EntertainmentQuizQuestion("Quelle saison vient après le printemps ?", listOf("L'hiver", "L'automne", "L'été", "Aucune"), 2, "L'été vient après le printemps."),
    EntertainmentQuizQuestion("Quel pays est célèbre pour les pyramides de Gizeh ?", listOf("Mexique", "Égypte", "Inde", "Pérou"), 1, "Les pyramides de Gizeh se trouvent en Égypte."),
    EntertainmentQuizQuestion("Combien de degrés mesure un angle droit ?", listOf("45°", "90°", "120°", "180°"), 1, "Un angle droit mesure 90 degrés."),
    EntertainmentQuizQuestion("Quel est le satellite naturel de la Terre ?", listOf("Mars", "Le Soleil", "La Lune", "Phobos"), 2, "La Lune est le satellite naturel de la Terre."),
    EntertainmentQuizQuestion("Quel animal pond des œufs ?", listOf("Chat", "Poule", "Vache", "Chien"), 1, "La poule pond des œufs."),
    EntertainmentQuizQuestion("Quelle est la capitale du Canada ?", listOf("Toronto", "Montréal", "Ottawa", "Vancouver"), 2, "Ottawa est la capitale du Canada."),
    EntertainmentQuizQuestion("Quel instrument possède généralement 88 touches ?", listOf("Guitare", "Piano", "Flûte", "Violon"), 1, "Un piano standard possède 88 touches."),
    EntertainmentQuizQuestion("Quel est le contraire de « augmenter » ?", listOf("Grandir", "Diminuer", "Ajouter", "Monter"), 1, "Diminuer signifie rendre plus petit ou moins important."),
    EntertainmentQuizQuestion("Quelle énergie produit un panneau photovoltaïque ?", listOf("Électricité", "Essence", "Charbon", "Vapeur"), 0, "Un panneau photovoltaïque transforme la lumière en électricité."),
    EntertainmentQuizQuestion("Quel continent est le plus vaste ?", listOf("Europe", "Afrique", "Asie", "Océanie"), 2, "L'Asie est le continent le plus vaste."),
    EntertainmentQuizQuestion("Quel est le résultat de 144 ÷ 12 ?", listOf("10", "11", "12", "14"), 2, "144 divisé par 12 égale 12."),
    EntertainmentQuizQuestion("Quel animal est connu pour changer de couleur ?", listOf("Chameau", "Caméléon", "Loup", "Panda"), 1, "Le caméléon peut modifier sa coloration."),
    EntertainmentQuizQuestion("Quelle mer borde le nord de l'Algérie ?", listOf("Mer Rouge", "Mer Méditerranée", "Mer Noire", "Mer Baltique"), 1, "Le nord de l'Algérie donne sur la mer Méditerranée."),
    EntertainmentQuizQuestion("Quel est l'état de l'eau sous forme de glace ?", listOf("Liquide", "Gazeux", "Solide", "Plasma"), 2, "La glace est de l'eau à l'état solide."),
    EntertainmentQuizQuestion("Combien de mois compte une année ?", listOf("10", "11", "12", "13"), 2, "Une année civile compte douze mois."),
    EntertainmentQuizQuestion("Quel est le nom de notre galaxie ?", listOf("Andromède", "Voie lactée", "Sombrero", "Whirlpool"), 1, "Notre système solaire se trouve dans la Voie lactée.")
)

internal fun isEntertainmentQuizAnswerCorrect(questionIndex: Int, answerIndex: Int): Boolean =
    entertainmentQuizQuestions.getOrNull(questionIndex)?.correctAnswer == answerIndex

@Composable
fun EntertainmentHubScreen(onBack: () -> Unit, initialTab: String = "CULTURE") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewPlayer = remember(context) { ExoPlayer.Builder(context).build() }
    var activePreview by remember { mutableStateOf("") }
    DisposableEffect(previewPlayer) { onDispose { previewPlayer.release() } }
    val tabs = listOf("CULTURE", "PLANÈTE", "LIVRES", "MUSIQUE", "ACTUALITÉS", "ENFANTS", "QUIZ")
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var query by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<EntertainmentEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var questionIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var score by remember { mutableIntStateOf(0) }
    var answered by remember { mutableStateOf(false) }
    var quizFinished by remember { mutableStateOf(false) }

    fun search() {
        if (query.isBlank()) {
            error = "Saisissez un sujet, un livre ou un artiste pour commencer."
            return
        }
        val selectedTab = tab
        val searchTerm = query.trim()
        scope.launch {
            loading = true
            error = ""
            try {
                val result = withContext(Dispatchers.IO) {
                    when (selectedTab) {
                        "LIVRES" -> searchEntertainmentBooks(searchTerm)
                        "MUSIQUE" -> searchEntertainmentMusic(searchTerm)
                        "ACTUALITÉS" -> searchEntertainmentNews(searchTerm)
                        "ENFANTS" -> searchEntertainmentWiki(searchTerm, "fr.vikidia.org")
                        "PLANÈTE" -> searchEntertainmentWiki(searchTerm, "fr.wikipedia.org")
                        else -> searchEntertainmentWiki(searchTerm, "fr.wikipedia.org")
                    }
                }
                entries = result
                if (result.isEmpty()) error = "Aucun résultat trouvé. Essayez un autre terme."
            } catch (exception: Exception) {
                entries = emptyList()
                error = "Source momentanément indisponible : ${exception.message ?: "erreur réseau"}"
            } finally {
                loading = false
            }
        }
    }

    fun resetQuiz() {
        questionIndex = 0
        selectedAnswer = -1
        score = 0
        answered = false
        quizFinished = false
    }

    // Load useful starter content as soon as a section opens; users should not land on an empty page.
    LaunchedEffect(tab) {
        previewPlayer.pause()
        previewPlayer.seekTo(0)
        activePreview = ""
        if (tab != "QUIZ") {
            query = when (tab) {
                "PLANÈTE" -> "planète Terre environnement système solaire"
                "LIVRES" -> "littérature jeunesse romans populaires"
                "MUSIQUE" -> "musique populaire"
                "ACTUALITÉS" -> "Algérie actualité"
                "ENFANTS" -> "sciences nature animaux"
                else -> "sciences histoire culture"
            }
            search()
        }
    }

    androidx.activity.compose.BackHandler(onBack = onBack)

    Column(
        Modifier.fillMaxSize().background(HubBackground).padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("←  RETOUR", color = HubAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.tvRemoteFocus(tab).clickable { onBack() }.padding(vertical = 8.dp))
            Spacer(Modifier.width(18.dp))
            Text("CULTURE & LOISIRS", color = HubText, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }
        Text("Apprendre, lire, écouter et jouer — un espace de découverte pour toute la famille.",
            color = HubMuted, fontSize = 11.sp)
        if (tab == "MUSIQUE" && activePreview.isNotBlank()) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF123B32)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("APERÇU : $activePreview", color = HubText, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Button(onClick = { previewPlayer.pause(); activePreview = "" }, modifier = Modifier.tvRemoteFocus(tab)) { Text("ARRÊTER") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEach { item ->
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                        .background(if (tab == item) HubAccent else Color.White.copy(alpha = .07f))
                        .tvRemoteFocus(tab).clickable {
                            tab = item
                            entries = emptyList()
                            error = ""
                            query = ""
                            if (item == "QUIZ") resetQuiz()
                        }.padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item, color = if (tab == item) Color.White else HubMuted,
                        fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        if (tab == "QUIZ") {
            if (quizFinished) {
                Column(Modifier.fillMaxWidth().padding(top = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("BRAVO !", color = HubAccent, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("$score / ${entertainmentQuizQuestions.size}", color = HubText, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    Text("Votre résultat au quiz de culture générale.", color = HubMuted, fontSize = 12.sp)
                    Button( modifier = Modifier.tvRemoteFocus(tab),onClick = { resetQuiz() }, colors = ButtonDefaults.buttonColors(containerColor = HubAccent)) {
                        Text("REJOUER")
                    }
                }
            } else {
                val question = entertainmentQuizQuestions[questionIndex]
                Text("QUESTION ${questionIndex + 1} / ${entertainmentQuizQuestions.size}",
                    color = HubAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(question.question, color = HubText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                question.answers.forEachIndexed { index, answer ->
                    val selected = selectedAnswer == index
                    val correct = answered && index == question.correctAnswer
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (correct) Color(0xFF174B3A) else if (selected) HubAccent.copy(alpha = .28f) else Color.White.copy(alpha = .07f))
                            .tvRemoteFocus(tab).clickable(enabled = !answered) { selectedAnswer = index }
                            .padding(15.dp)
                    ) {
                        Text(answer, color = HubText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (answered) Text(question.explanation, color = HubMuted, fontSize = 11.sp)
                Button( modifier = Modifier.tvRemoteFocus(tab),
                    onClick = {
                        if (!answered && selectedAnswer >= 0) {
                            if (isEntertainmentQuizAnswerCorrect(questionIndex, selectedAnswer)) score++
                            answered = true
                        } else if (answered) {
                            if (questionIndex == entertainmentQuizQuestions.lastIndex) quizFinished = true
                            else {
                                questionIndex++
                                selectedAnswer = -1
                                answered = false
                            }
                        }
                    },
                    enabled = answered || selectedAnswer >= 0,
                    colors = ButtonDefaults.buttonColors(containerColor = HubAccent)
                ) { Text(if (answered) if (questionIndex == entertainmentQuizQuestions.lastIndex) "VOIR LE RÉSULTAT" else "QUESTION SUIVANTE" else "VALIDER") }
            }
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(when (tab) {
                    "PLANÈTE" -> "Planète, espace, nature ou environnement"
                    "LIVRES" -> "Titre ou auteur"
                    "MUSIQUE" -> "Artiste ou morceau"
                    "ACTUALITÉS" -> "Sujet, pays ou événement"
                    "ENFANTS" -> "Sujet éducatif"
                    else -> "Histoire, science, pays, personnage…"
                }, color = HubMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = HubText, unfocusedTextColor = HubText,
                    focusedBorderColor = HubAccent, unfocusedBorderColor = HubMuted.copy(alpha = .45f),
                    cursorColor = HubAccent
                )
            )
            Button( modifier = Modifier.tvRemoteFocus(tab),onClick = { search() }, enabled = !loading,
                colors = ButtonDefaults.buttonColors(containerColor = HubAccent)) {
                Text("RECHERCHER")
            }
            if (loading) CircularProgressIndicator(color = HubAccent, modifier = Modifier.size(28.dp))
            if (error.isNotBlank()) Text(error, color = Color(0xFFFFB4AB), fontSize = 11.sp)
            if (entries.isEmpty() && !loading && error.isBlank()) {
                Text(when (tab) {
                    "PLANÈTE" -> "Découvrez la Terre, le système solaire, les sciences et l’environnement."
                    "LIVRES" -> "Explorez les livres et découvrez leurs auteurs."
                    "MUSIQUE" -> "Recherchez des artistes et ouvrez leurs pages musicales officielles."
                    "ACTUALITÉS" -> "Recherchez les dernières actualités publiées par des médias accessibles via Google Actualités."
                    "ENFANTS" -> "Découvrez des articles éducatifs adaptés à la jeunesse via Vikidia."
                    else -> "Explorez les connaissances, les sciences, l'histoire et les cultures du monde."
                }, color = HubMuted, fontSize = 12.sp)
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(entries) { entry ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                            .background(Color.White.copy(alpha = .065f))
                            .tvRemoteFocus(tab).clickable {
                                if (tab != "MUSIQUE" || entry.previewUrl.isNullOrBlank()) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry.url))) }
                                }
                            }.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!entry.imageUrl.isNullOrBlank()) {
                            AsyncImage(model = entry.imageUrl, contentDescription = null,
                                modifier = Modifier.size(70.dp, 88.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(entry.title, color = HubText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            if (entry.subtitle.isNotBlank()) Text(entry.subtitle, color = HubAccent, fontSize = 10.sp)
                            if (entry.summary.isNotBlank()) Text(entry.summary, color = HubMuted, fontSize = 10.sp, maxLines = 3)
                            if (tab == "MUSIQUE" && !entry.previewUrl.isNullOrBlank()) {
                                Button(modifier = Modifier.tvRemoteFocus(tab), onClick = {
                                    runCatching {
                                        previewPlayer.setMediaItem(MediaItem.fromUri(entry.previewUrl))
                                        previewPlayer.prepare()
                                        previewPlayer.playWhenReady = true
                                        activePreview = entry.title
                                    }
                                }, colors = ButtonDefaults.buttonColors(containerColor = HubAccent)) {
                                    Text(if (activePreview == entry.title) "ÉCOUTE EN COURS" else "ÉCOUTER L’EXTRAIT (30 S)")
                                }
                            }
                            Text("OUVRIR LA SOURCE  ↗", color = HubAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun entertainmentGetJson(url: String): JSONObject {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12000
        readTimeout = 18000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "LILI8K-Entertainment/1.0 (Android)")
    }
    try {
        val code = connection.responseCode
        check(code in 200..299) { "HTTP $code" }
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        check(body.length <= 3_000_000) { "Réponse trop volumineuse" }
        return JSONObject(body)
    } finally {
        connection.disconnect()
    }
}

private fun entertainmentEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

private fun searchEntertainmentWiki(query: String, domain: String): List<EntertainmentEntry> {
    val url = "https://$domain/w/api.php?action=query&list=search&srsearch=${entertainmentEncode(query)}&srlimit=20&format=json"
    val results = entertainmentGetJson(url).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
    return (0 until results.length()).mapNotNull { index ->
        val item = results.optJSONObject(index) ?: return@mapNotNull null
        val title = item.optString("title").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val pageId = item.optLong("pageid")
        val summary = item.optString("snippet").replace(Regex("<[^>]*>"), "").replace("&quot;", "\"")
            .replace("&#039;", "'").replace("&amp;", "&")
        EntertainmentEntry(title, if (domain.startsWith("fr.vikidia")) "Vikidia · Jeunesse" else "Wikipédia · Culture",
            summary, null, "https://$domain/?curid=$pageId")
    }
}

private fun searchEntertainmentBooks(query: String): List<EntertainmentEntry> {
    val url = "https://openlibrary.org/search.json?q=${entertainmentEncode(query)}&limit=20"
    val docs = entertainmentGetJson(url).optJSONArray("docs") ?: return emptyList()
    return (0 until docs.length()).mapNotNull { index ->
        val item = docs.optJSONObject(index) ?: return@mapNotNull null
        val title = item.optString("title").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val authors = item.optJSONArray("author_name")
        val author = if (authors != null && authors.length() > 0) authors.optString(0) else "Auteur non renseigné"
        val year = item.optInt("first_publish_year", 0).takeIf { it > 0 }?.toString().orEmpty()
        val coverId = item.optLong("cover_i", 0).takeIf { it > 0 }
        val key = item.optString("key")
        EntertainmentEntry(title, listOf(author, year).filter { it.isNotBlank() }.joinToString(" · "),
            "Notice bibliographique du catalogue Open Library.", coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" },
            if (key.startsWith("/")) "https://openlibrary.org$key" else "https://openlibrary.org/search?q=${entertainmentEncode(title)}")
    }
}

private fun searchEntertainmentMusic(query: String): List<EntertainmentEntry> {
    val url = "https://itunes.apple.com/search?term=${entertainmentEncode(query)}&entity=song&limit=20"
    val results = entertainmentGetJson(url).optJSONArray("results") ?: return emptyList()
    return (0 until results.length()).mapNotNull { index ->
        val item = results.optJSONObject(index) ?: return@mapNotNull null
        val title = item.optString("trackName").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val artist = item.optString("artistName")
        val album = item.optString("collectionName")
        val artwork = item.optString("artworkUrl100").takeIf { it.startsWith("https://") }
        val link = item.optString("trackViewUrl").takeIf { it.startsWith("https://") } ?: return@mapNotNull null
        val preview = item.optString("previewUrl").takeIf { it.startsWith("https://") }
        EntertainmentEntry(title, listOf(artist, album).filter { it.isNotBlank() }.joinToString(" · "),
            if (preview != null) "Extrait officiel de 30 secondes disponible. Le morceau complet reste sur le service du titulaire des droits."
            else "Fiche musicale officielle. Aucun extrait n’est fourni pour ce titre.",
            artwork, link, preview)
    }
}

private fun searchEntertainmentNews(query: String): List<EntertainmentEntry> {
    val url = "https://news.google.com/rss/search?q=${entertainmentEncode(query)}&hl=fr&gl=FR&ceid=FR:fr"
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12000
        readTimeout = 18000
        setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml")
        setRequestProperty("User-Agent", "LILI8K-Entertainment/1.0 (Android)")
    }
    val xml = try {
        val code = connection.responseCode
        check(code in 200..299) { "HTTP $code" }
        connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.also {
            check(it.length <= 3_000_000) { "Réponse trop volumineuse" }
        }
    } finally {
        connection.disconnect()
    }
    val parser = Xml.newPullParser()
    parser.setInput(StringReader(xml))
    val entries = mutableListOf<EntertainmentEntry>()
    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT && entries.size < 20) {
        if (event == XmlPullParser.START_TAG && parser.name == "item") {
            var title = ""
            var link = ""
            var description = ""
            var date = ""
            var inside = true
            while (inside && parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "title" -> title = parser.nextText()
                        "link" -> link = parser.nextText()
                        "description" -> description = parser.nextText()
                        "pubDate" -> date = parser.nextText()
                    }
                } else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "item") {
                    inside = false
                }
            }
            if (title.isNotBlank() && link.startsWith("https://")) {
                entries += EntertainmentEntry(
                    title = title,
                    subtitle = date,
                    summary = description.replace(Regex("<[^>]*>"), " ").replace("&amp;", "&")
                        .replace("&quot;", "\"").take(240),
                    imageUrl = null,
                    url = link
                )
            }
        }
        event = parser.next()
    }
    return entries
}
