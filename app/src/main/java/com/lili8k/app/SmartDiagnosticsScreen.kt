package com.lili8k.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DiagBgTop = Color(0xFF071326)
private val DiagBgBottom = Color(0xFF141033)
private val DiagCyan = Color(0xFF35D5E8)
private val DiagViolet = Color(0xFF9B8CFF)
private val DiagText = Color(0xFFF4F0FA)
private val DiagMuted = Color(0xFFAEB5C8)
private val DiagCard = Color(0xCC10203C)
private val DiagOk = Color(0xFF4ADE80)
private val DiagSlow = Color(0xFFFBBF24)
private val DiagFail = Color(0xFFF87171)
private val DiagUnknown = Color(0xFF94A3B8)

private fun statusColor(health: ChannelHealth): Color = when (health) {
    ChannelHealth.WORKING -> DiagOk
    ChannelHealth.SLOW -> DiagSlow
    ChannelHealth.FAILED -> DiagFail
    ChannelHealth.UNVERIFIED -> DiagUnknown
}

private fun statusLabel(health: ChannelHealth): String = when (health) {
    ChannelHealth.WORKING -> "WORKING"
    ChannelHealth.SLOW -> "SLOW"
    ChannelHealth.FAILED -> "FAILED"
    ChannelHealth.UNVERIFIED -> "UNVERIFIED"
}

@Composable
fun SmartDiagnosticsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sources by remember { mutableStateOf<List<BrowserSubscription>>(emptyList()) }
    var selectedKey by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("") }
    var diagnosis by remember { mutableStateOf<SmartSubscriptionDiagnosis?>(null) }
    var reports by remember { mutableStateOf<List<ChannelTestReport>>(emptyList()) }
    var progressDone by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf<ChannelHealth?>(null) }
    var errorMessage by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        sources = withContext(Dispatchers.IO) { allBrowserSubscriptions(context) }
        selectedKey = sources.lastOrNull { it.key == latestBrowserSubscription(context)?.key }?.key
            ?: sources.lastOrNull()?.key.orEmpty()
    }

    val selected = sources.firstOrNull { it.key == selectedKey }
    val summary = remember(reports) { SmartChannelValidator.summarize(reports) }
    val visible = remember(reports, filter) {
        if (filter == null) reports else reports.filter { it.health == filter }
    }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DiagBgTop, DiagBgBottom)))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButtonDiag("‹ " + "Retour", onClick = onBack)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("DIAGNOSTIC INTELLIGENT", color = DiagCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Abonnements & chaînes IPTV", color = DiagText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (sources.isEmpty()) {
            DiagCardView {
                Text("Aucun abonnement enregistré.", color = DiagText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Ajoutez un abonnement (M3U/M3U8, Xtream, Stalker ou lien direct) dans les réglages avant de lancer le diagnostic.", color = DiagMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("Choisissez l'abonnement à vérifier :", color = DiagMuted, fontSize = 12.sp)
            }
            items(sources, key = { it.key }) { source ->
                val active = source.key == selectedKey
                Row(
                    Modifier.fillMaxWidth().background(
                        if (active) Color(0x3324C4D8) else DiagCard, RoundedCornerShape(14.dp)
                    ).border(1.dp, if (active) DiagCyan else Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                        .clickable(enabled = !busy) { selectedKey = source.key; reports = emptyList(); diagnosis = null }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(source.name.ifBlank { source.server }, color = DiagText, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${source.type.uppercase()} • ${source.server}", color = DiagMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (active) Text("ACTIF", color = DiagCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            item {
                Button(
                    onClick = {
                        val source = selected ?: return@Button
                        if (busy) return@Button
                        val item = SavedSubscription(source.name, source.type, source.server, source.username, source.password, source.mac)
                        busy = true
                        reports = emptyList()
                        diagnosis = null
                        errorMessage = ""
                        progressDone = 0
                        progressTotal = 0
                        scope.launch {
                            try {
                                phase = "Connexion, authentification et lecture de toutes les catégories…"
                                val result = SmartSubscriptionDiagnostic.diagnoseSubscription(item)
                                diagnosis = result
                                val catalog = result.catalog
                                if (catalog != null) {
                                    phase = "Test de toutes les chaînes (${catalog.channels.size}) avec ${ChannelTestConfig().maxConcurrency} connexions simultanées…"
                                    progressTotal = catalog.channels.size
                                    reports = SmartSubscriptionDiagnostic.testChannels(
                                        item = item,
                                        channels = catalog.channels,
                                        config = ChannelTestConfig(),
                                        onProgress = { done, _, _ -> progressDone = done }
                                    )
                                }
                            } catch (error: Throwable) {
                                if (error is kotlinx.coroutines.CancellationException) throw error
                                errorMessage = SmartSubscriptionCatalogLoader.friendlyMessage(error)
                            } finally {
                                busy = false
                                phase = ""
                            }
                        }
                    },
                    enabled = !busy && selected != null,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DiagCyan, contentColor = Color(0xFF04101C)),
                    shape = RoundedCornerShape(16.dp)
                ) { Text(if (busy) "ANALYSE EN COURS…" else "TESTER L'ABONNEMENT ET TOUTES SES CHAÎNES", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
            }
            if (errorMessage.isNotBlank()) item {
                DiagCardView { Text(errorMessage, color = DiagFail, fontSize = 12.sp) }
            }
            if (busy) item {
                val fraction = if (progressTotal > 0) progressDone.toFloat() / progressTotal else 0f
                DiagCardView {
                    Text(phase, color = DiagViolet, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).background(Color(0x33FFFFFF), RoundedCornerShape(8.dp))) {
                        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).background(Brush.horizontalGradient(listOf(DiagCyan, DiagViolet)), RoundedCornerShape(8.dp)))
                    }
                    Text("$progressDone / $progressTotal chaînes testées", color = DiagMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
            diagnosis?.let { diag ->
                item {
                    DiagCardView {
                        Text("RÉSULTAT DE L'ABONNEMENT", color = DiagCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text(diag.subscriptionName, color = DiagText, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 4.dp))
                        Text("Protocole : ${diag.protocol} • Connexion : ${if (diag.connectionOk) "OK" else "ÉCHEC"} • Authentification : ${if (diag.authenticationOk) "OK" else "REFUSÉE"}", color = DiagMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                        diag.catalog?.let { catalog ->
                            Text("Live : ${catalog.liveCount}  •  Films : ${catalog.movieCount}  •  Séries : ${catalog.seriesCount}  •  Total : ${catalog.channels.size}", color = DiagText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                            catalog.warnings.forEach { warning ->
                                Text("⚠ $warning", color = DiagSlow, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                        diag.error?.let { Text("Erreur : $it", color = DiagFail, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
                        diag.networkDiagnostic?.let { network ->
                            Text("${network.title} : ${network.explanation}", color = DiagMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                            Text("Action : ${network.suggestedAction}", color = DiagViolet, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
            if (reports.isNotEmpty()) {
                item {
                    DiagCardView {
                        Text("RÉSULTAT DU TEST DES CHAÎNES", color = DiagCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text("${summary.total} testées • ${summary.working} WORKING • ${summary.slow} SLOW • ${summary.failed} FAILED • ${summary.unverified} UNVERIFIED", color = DiagText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                        Text("Aucune chaîne n'est supprimée : les échecs restent dans la liste pour être réessayés.", color = DiagMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf<ChannelHealth?>(null, ChannelHealth.WORKING, ChannelHealth.SLOW, ChannelHealth.FAILED, ChannelHealth.UNVERIFIED).forEach { option ->
                                val label = option?.let(::statusLabel) ?: "TOUS"
                                val active = filter == option
                                Text(
                                    label,
                                    color = if (active) Color(0xFF04101C) else DiagText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.background(
                                        if (active) DiagCyan else Color(0x22FFFFFF), RoundedCornerShape(20.dp)
                                    ).clickable { filter = option }.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                itemsIndexed(visible, key = { index, report -> "${report.channel.streamUrl}|${report.channel.name}|$index" }) { _, report ->
                    Row(
                        Modifier.fillMaxWidth().background(DiagCard, RoundedCornerShape(12.dp)).padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(Modifier.padding(top = 4.dp).size(9.dp).background(statusColor(report.health), RoundedCornerShape(9.dp)))
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(report.channel.name, color = DiagText, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${report.category.name} • ${report.channel.group.ifBlank { "Sans catégorie" }}", color = DiagMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (report.reason.isNotBlank()) Text(report.reason, color = statusColor(report.health), fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp))
                            report.httpCode?.let { Text("HTTP $it • ${report.elapsedMs} ms • ${report.attempts} tentative(s)", color = DiagMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp)) }
                        }
                        Text(statusLabel(report.health), color = statusColor(report.health), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 6.dp, top = 2.dp))
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun TextButtonDiag(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
        Text(text, color = DiagCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DiagCardView(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(DiagCard, RoundedCornerShape(16.dp))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp)).padding(13.dp),
        content = content
    )
}
