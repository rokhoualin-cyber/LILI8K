package com.lili8k.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SmartSearchHit(
    val id: String,
    val title: String,
    val detail: String,
    val image: String?,
    val url: String,
    val playable: Boolean,
    val category: String
)

private val SearchBackground = Color(0xFF07101F)
private val SearchAccent = Color(0xFF4B8DFF)
private val SearchText = Color(0xFFF1F5FA)

@Composable
fun SmartSearchScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<SmartSearchHit>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("ابحث في اشتراكاتك والقنوات المفتوحة والأفلام والمسلسلات.") }
    var currentHit by remember { mutableStateOf<SmartSearchHit?>(null) }
    val player = remember(context) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("LILI8K-Android/0.11")
            .setAllowCrossProtocolRedirects(true)
        val mediaSourceFactory = DefaultMediaSourceFactory(
            DefaultDataSource.Factory(context, httpFactory)
        )
        ExoPlayer.Builder(context).setMediaSourceFactory(mediaSourceFactory).build()
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }
    BackHandler {
        if (currentHit != null) {
            player.stop()
            currentHit = null
        } else onBack()
    }

    fun runSearch() {
        val term = query.trim()
        if (term.length < 2) {
            status = "اكتب حرفين على الأقل للبحث."
            hits = emptyList()
            return
        }
        scope.launch {
            loading = true
            status = "جارٍ البحث في جميع المصادر..."
            try {
                val result = withContext(Dispatchers.IO) {
                    val found = ArrayList<SmartSearchHit>()
                    val sources = allBrowserSubscriptions(context)
                    val sections: List<String> = listOf("LIVE TV", "FILMS", "SERIES", "SPORT")
                    val subscriptionHits: List<M3uChannel> = sources
                        .flatMap { source: BrowserSubscription ->
                            sections.flatMap { section: String ->
                                runCatching<List<M3uChannel>> {
                                    loadChannelsForSource(source, section)
                                }.getOrDefault(emptyList<M3uChannel>())
                            }
                        }
                        .distinctBy { channel: M3uChannel -> browserChannelIdentity(channel) }
                        .filter { channel: M3uChannel ->
                            channel.name.contains(term, true) || channel.group.contains(term, true)
                        }
                        .take(80)
                    subscriptionHits.forEach { channel ->
                        found.add(
                            SmartSearchHit(
                                id = "sub-" + browserChannelIdentity(channel).hashCode(),
                                title = channel.name,
                                detail = "اشتراكك · " + channel.group.ifBlank { channel.sourceType },
                                image = channel.logo.takeIf { it.startsWith("http") },
                                url = channel.streamUrl,
                                playable = channel.streamUrl.startsWith("http", true),
                                category = "اشتراكاتك"
                            )
                        )
                    }

                    runCatching { loadWorldChannels(query = term).take(30) }.getOrDefault(emptyList()).forEach { item ->
                        found.add(SmartSearchHit(item.id, item.title, "قناة مفتوحة · ${item.details}", item.imageUrl,
                            item.actionUrl, true, "قنوات مفتوحة"))
                    }
                    // Search actual direct-play VOD sources before adding metadata-only discovery hits.
                    listOf("movie", "series").forEach { mediaType ->
                        runCatching { loadWorldFreeVod(mediaType) }.getOrDefault(emptyList())
                            .filter { it.title.contains(term, true) || it.details.contains(term, true) }
                            .take(20)
                            .forEach { item ->
                                found.add(SmartSearchHit(
                                    item.id, item.title, "فيديو مباشر · ${item.details}", item.imageUrl,
                                    item.actionUrl, true, if (mediaType == "movie") "أفلام قابلة للمشاهدة" else "مسلسلات قابلة للمشاهدة"
                                ))
                            }
                    }

                    runCatching { searchWorldMovies(term).take(15) }.getOrDefault(emptyList()).forEach { item ->
                        found.add(SmartSearchHit(item.id, item.title, "فيلم · ${item.details}", item.imageUrl,
                            item.actionUrl, false, "أفلام ومعلومات"))
                    }
                    runCatching { searchWorldShows(term).take(15) }.getOrDefault(emptyList()).forEach { item ->
                        found.add(SmartSearchHit(item.id, item.title, "مسلسل · ${item.details}", item.imageUrl,
                            item.actionUrl, false, "أفلام ومعلومات"))
                    }
                    found.distinctBy { it.id }.take(140)
                }
                hits = result
                status = if (result.isEmpty()) "لا توجد نتائج مطابقة في المصادر المتاحة."
                    else "تم العثور على ${result.size} نتيجة."
            } catch (e: Exception) {
                hits = emptyList()
                status = "تعذّر إكمال البحث. تحقق من الإنترنت ثم أعد المحاولة."
            } finally {
                loading = false
            }
        }
    }

    Column(Modifier.fillMaxSize().background(SearchBackground).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("← رجوع", color = SearchAccent, fontWeight = FontWeight.Bold,
                modifier = Modifier.tvRemoteFocus("SEARCH").clickable { if (currentHit != null) { player.stop(); currentHit = null } else onBack() }.padding(8.dp))
            Spacer(Modifier.width(16.dp))
            Text("البحث الذكي", color = SearchText, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = query, onValueChange = { query = it },
                modifier = Modifier.weight(1f), singleLine = true,
                label = { Text("اسم قناة أو فيلم أو مسلسل") })
            Button( modifier = Modifier.tvRemoteFocus("SEARCH"),onClick = { runSearch() }, enabled = !loading,
                colors = ButtonDefaults.buttonColors(containerColor = SearchAccent)) {
                Text(if (loading) "..." else "بحث")
            }
        }
        Text(status, color = SearchText.copy(alpha = .7f), fontSize = 12.sp)
        if (currentHit != null) {
            val active = currentHit!!
            Text(active.title, color = SearchAccent, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            AndroidView(
                factory = { viewContext -> PlayerView(viewContext).apply { this.player = player; useController = true } },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
            Text(active.detail, color = SearchText.copy(alpha = .65f), fontSize = 11.sp)
            Button( modifier = Modifier.tvRemoteFocus("SEARCH"),onClick = { player.stop(); currentHit = null },
                colors = ButtonDefaults.buttonColors(containerColor = SearchAccent)) { Text("إغلاق المشغّل") }
        } else {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(hits, key = { it.id }) { hit ->
                    var focused by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.focusable().tvRemoteFocus("SEARCH").clickable {
                            if (hit.playable) {
                                currentHit = hit
                                player.setMediaItem(MediaItem.fromUri(hit.url))
                                player.prepare()
                                player.play()
                            } else {
                                status = "هذه نتيجة معلوماتية فقط ولا تحتوي على رابط فيديو مباشر. لن نفتح المتصفح أو نعرضها كأنها قابلة للمشاهدة. اختر نتيجة تحمل مصدراً قابلاً للتشغيل داخل LILI8K."
                            }
                        }
                        .background(if (focused) Color(0xFF203D64) else Color(0xFF142744), RoundedCornerShape(12.dp))
                        .border(if (focused) 2.dp else 1.dp, if (focused) SearchAccent else Color.White.copy(alpha = .1f), RoundedCornerShape(12.dp))
                        .padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (hit.image != null) AsyncImage(model = hit.image, contentDescription = null,
                            modifier = Modifier.size(62.dp), contentScale = ContentScale.Crop)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(hit.title, color = SearchText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(hit.detail, color = SearchText.copy(alpha = .65f), fontSize = 10.sp)
                            Text(if (hit.playable) "▶ تشغيل" else "عرض المعلومات", color = SearchAccent, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}
