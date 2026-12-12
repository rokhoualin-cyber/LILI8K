package com.lili8k.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val SportBg = Color(0xFF07101F)
private val SportAccent = Color(0xFF4B8DFF)
private val SportText = Color(0xFFF1F5FA)
private data class SportMatch(val id:String,val league:String,val home:String,val away:String,val hs:String,val ascore:String,val date:String,val status:String,val state:String)
private data class SportNews(val title:String,val summary:String,val date:String,val url:String)

private fun sportJson(url:String):JSONObject {
    val c=URL(url).openConnection() as HttpURLConnection
    c.connectTimeout=12000; c.readTimeout=15000
    c.setRequestProperty("Accept","application/json")
    c.setRequestProperty("User-Agent","LILI8K-Android/0.3")
    try {
        if(c.responseCode !in 200..299) error("Service sportif indisponible (${c.responseCode})")
        return JSONObject(c.inputStream.bufferedReader().use{it.readText()})
    } finally { c.disconnect() }
}
private fun loadSportMatches(league:String):List<SportMatch> {
    val root=sportJson("https://site.api.espn.com/apis/site/v2/sports/soccer/$league/scoreboard")
    val events=root.optJSONArray("events") ?: return emptyList()
    val leagueName=root.optJSONArray("leagues")?.optJSONObject(0)?.optString("name").orEmpty()
    return (0 until events.length()).mapNotNull { i ->
        val e=events.optJSONObject(i) ?: return@mapNotNull null
        val comp=e.optJSONArray("competitions")?.optJSONObject(0)
        val teams=comp?.optJSONArray("competitors") ?: return@mapNotNull null
        var home="Domicile"; var away="Extérieur"; var hs="–"; var ascore="–"
        for(j in 0 until teams.length()) {
            val t=teams.optJSONObject(j) ?: continue
            val n=t.optJSONObject("team")?.optString("displayName").orEmpty().ifBlank{"Équipe"}
            if(t.optString("homeAway")=="home"){home=n;hs=t.optString("score","–")}else{away=n;ascore=t.optString("score","–")}
        }
        val st=comp?.optJSONObject("status")?.optJSONObject("type")
        SportMatch(e.optString("id"),leagueName,home,away,hs,ascore,e.optString("date"),st?.optString("shortDetail").orEmpty(),st?.optString("state").orEmpty())
    }
}
private fun loadSportNews(league:String):List<SportNews> {
    val a=sportJson("https://site.api.espn.com/apis/site/v2/sports/soccer/$league/news").optJSONArray("articles") ?: return emptyList()
    return (0 until a.length()).mapNotNull { i ->
        val x=a.optJSONObject(i) ?: return@mapNotNull null
        val title=x.optString("headline")
        if(title.isBlank()) null else SportNews(title,x.optString("description"),x.optString("published"),x.optJSONObject("links")?.optJSONObject("web")?.optString("href").orEmpty())
    }
}
private fun sportDate(value:String)=runCatching {
    val input=SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'",Locale.US).apply{timeZone=TimeZone.getTimeZone("UTC")}
    val date=input.parse(value) ?: return@runCatching value
    SimpleDateFormat("dd/MM  HH:mm",Locale.getDefault()).format(date)
}.getOrDefault(value)

private fun postSportScoreNotification(context: android.content.Context, match: SportMatch) {
    val manager = context.getSystemService(NotificationManager::class.java)
    val channelId = "lili8k_sport_scores"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.createNotificationChannel(NotificationChannel(channelId, "تنبيهات النتائج الرياضية", NotificationManager.IMPORTANCE_DEFAULT))
    }
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        android.app.Notification.Builder(context, channelId)
    } else {
        @Suppress("DEPRECATION")
        android.app.Notification.Builder(context)
    }
    val notification = builder
        .setSmallIcon(context.applicationInfo.icon)
        .setContentTitle("تحديث نتيجة: ${match.home} - ${match.away}")
        .setContentText("${match.hs} - ${match.ascore} · ${match.league}")
        .setStyle(android.app.Notification.BigTextStyle().bigText("${match.home} ${match.hs} - ${match.ascore} ${match.away}"))
        .setAutoCancel(true)
        .build()
    manager.notify(match.id.hashCode(), notification)
}

@Composable
fun SportCenterScreen(onBack:()->Unit, onOpenSportDocs:()->Unit = {}, onOpenSportChannels:()->Unit = {}) {
    val context= LocalContext.current
    val scope= rememberCoroutineScope()
    val leagues=listOf("eng.1" to "ANGLETERRE","esp.1" to "ESPAGNE","fra.1" to "FRANCE","ger.1" to "ALLEMAGNE","ita.1" to "ITALIE","uefa.champions" to "LIGUE DES CHAMPIONS")
    var league by remember{mutableStateOf("eng.1")}
    var tab by remember{mutableStateOf("MATCHS")}
    var matches by remember{mutableStateOf<List<SportMatch>>(emptyList())}
    var news by remember{mutableStateOf<List<SportNews>>(emptyList())}
    var loading by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf("")}
    var updated by remember{mutableStateOf("")}
    val sportPrefs = remember(context) { context.getSharedPreferences("lili8k_sport_alerts", android.content.Context.MODE_PRIVATE) }
    var notificationsEnabled by remember { mutableStateOf(sportPrefs.getBoolean("enabled", false)) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsEnabled = granted || Build.VERSION.SDK_INT < 33
        sportPrefs.edit().putBoolean("enabled", notificationsEnabled).apply()
    }
    fun refresh() {
        loading=true; error=""
        val selectedLeague=league; val selectedTab=tab
        scope.launch {
            try {
                if(selectedTab=="MATCHS") {
                    val result=withContext(Dispatchers.IO){loadSportMatches(selectedLeague)}
                    if(league==selectedLeague && tab==selectedTab) {
                        if (notificationsEnabled) {
                            val canNotify = Build.VERSION.SDK_INT < 33 ||
                                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                            if (canNotify) result.filter { it.state == "in" }.forEach { match ->
                                val key = "score_${match.id}"
                                val current = "${match.hs}-${match.ascore}"
                                val previous = sportPrefs.getString(key, null)
                                if (previous != null && previous != current) postSportScoreNotification(context, match)
                                sportPrefs.edit().putString(key, current).apply()
                            }
                        }
                        matches=result
                    }
                } else {
                    val result=withContext(Dispatchers.IO){loadSportNews(selectedLeague)}
                    if(league==selectedLeague && tab==selectedTab) news=result
                }
                updated=SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date())
            } catch(e:Exception){error=e.message ?: "Erreur de chargement"}
            finally{loading=false}
        }
    }
    LaunchedEffect(league,tab){refresh()}
    LaunchedEffect(league,tab){while(true){delay(300000);refresh()}}
    Column(Modifier.fillMaxSize().background(SportBg).padding(22.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("← RETOUR",color=SportAccent,fontSize=13.sp,fontWeight=FontWeight.Bold,modifier=Modifier.tvRemoteFocus("SPORT").clickable{onBack()}.padding(8.dp))
            Spacer(Modifier.width(18.dp))
            Text("CENTRE SPORTIF",color=SportText,fontSize=20.sp,fontWeight=FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text("DOC. SPORT",color=SportAccent,fontSize=9.sp,fontWeight=FontWeight.Bold,
                modifier=Modifier.tvRemoteFocus("SPORT").clickable{onOpenSportDocs()}.padding(7.dp))
            Text("↻",color=SportAccent,fontSize=24.sp,modifier=Modifier.tvRemoteFocus("SPORT").clickable{refresh()}.padding(8.dp))
        }
        Text("Scores, calendrier et actualités du football",color=SportText.copy(alpha=.65f),fontSize=12.sp)
        Button(onClick = onOpenSportChannels, colors = ButtonDefaults.buttonColors(containerColor = SportAccent),
            modifier = Modifier.fillMaxWidth().tvRemoteFocus("SPORT")) {
            Text("▶ قنوات رياضية مباشرة من اشتراكاتك", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            Text("تنبيهات تغيّر النتائج", color=SportText, fontSize=11.sp, modifier=Modifier.weight(1f))
            Switch( modifier = Modifier.tvRemoteFocus("SPORT"),checked=notificationsEnabled, onCheckedChange={ enabled ->
                if (!enabled) {
                    notificationsEnabled=false
                    sportPrefs.edit().putBoolean("enabled",false).apply()
                } else if (Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notificationsEnabled=true
                    sportPrefs.edit().putBoolean("enabled",true).apply()
                }
            })
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("MATCHS","ACTUALITÉS").forEach { v ->
                val active=tab==v
                Box(Modifier.clip(RoundedCornerShape(18.dp)).background(if(active)SportAccent.copy(alpha=.18f) else Color.White.copy(alpha=.05f))
                    .border(1.dp,if(active)SportAccent else Color.White.copy(alpha=.15f),RoundedCornerShape(18.dp))
                    .tvRemoteFocus("SPORT").clickable{tab=v}.padding(horizontal=15.dp,vertical=9.dp)) {
                    Text(v,color=if(active)SportAccent else SportText,fontSize=10.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            leagues.forEach { (id,name) ->
                val active=league==id
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if(active)SportAccent.copy(alpha=.15f) else Color.White.copy(alpha=.04f))
                    .border(1.dp,if(active)SportAccent else Color.White.copy(alpha=.12f),RoundedCornerShape(12.dp))
                    .tvRemoteFocus("SPORT").clickable{league=id}.padding(horizontal=8.dp,vertical=8.dp)) {
                    Text(name,color=if(active)SportAccent else SportText.copy(alpha=.8f),fontSize=8.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
        Text(if(updated.isBlank())"Données ESPN" else "Mis à jour à $updated · Actualisation automatique toutes les 5 min",color=SportText.copy(alpha=.5f),fontSize=9.sp)
        Spacer(Modifier.height(8.dp))
        when {
            loading && (if(tab=="MATCHS")matches.isEmpty() else news.isEmpty()) -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator(color=SportAccent)}
            error.isNotBlank() && (if(tab=="MATCHS")matches.isEmpty() else news.isEmpty()) -> Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Text(error,color=SportText,fontSize=12.sp);Text("RÉESSAYER",color=SportAccent,modifier=Modifier.tvRemoteFocus("SPORT").clickable{refresh()}.padding(12.dp))}
            tab=="MATCHS" && matches.isEmpty() -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text("Aucun match disponible pour cette compétition.",color=SportText.copy(alpha=.7f),fontSize=12.sp)}
            tab=="ACTUALITÉS" && news.isEmpty() -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text("Aucune actualité disponible.",color=SportText.copy(alpha=.7f),fontSize=12.sp)}
            tab=="MATCHS" -> LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                items(matches,key={it.id}) { m ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF171725)).border(1.dp,Color.White.copy(alpha=.08f),RoundedCornerShape(12.dp)).padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            Text(m.league,color=SportAccent,fontSize=9.sp,fontWeight=FontWeight.Bold)
                            Text(if(m.state=="in")"EN DIRECT" else m.status.ifBlank{sportDate(m.date)},color=if(m.state=="in")SportAccent else SportText.copy(alpha=.65f),fontSize=9.sp)
                        }
                        Spacer(Modifier.height(7.dp))
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Text(m.home,color=SportText,fontSize=12.sp,modifier=Modifier.weight(1f),maxLines=2)
                            Text(m.hs,color=SportText,fontSize=18.sp,fontWeight=FontWeight.Black)
                            Text(" - ",color=SportText.copy(alpha=.6f))
                            Text(m.ascore,color=SportText,fontSize=18.sp,fontWeight=FontWeight.Black)
                            Text(m.away,color=SportText,fontSize=12.sp,modifier=Modifier.weight(1f),maxLines=2,textAlign=androidx.compose.ui.text.style.TextAlign.End)
                        }
                        Text(sportDate(m.date),color=SportText.copy(alpha=.5f),fontSize=9.sp)
                    }
                }
            }
            else -> LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                items(news,key={it.url+it.title}) { n ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF171725))
                        .border(1.dp,Color.White.copy(alpha=.08f),RoundedCornerShape(12.dp))
                        .tvRemoteFocus("SPORT").clickable{if(n.url.isNotBlank())runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(n.url)))}}.padding(13.dp)) {
                        Text(n.title,color=SportText,fontSize=13.sp,fontWeight=FontWeight.Bold)
                        if(n.summary.isNotBlank())Text(n.summary,color=SportText.copy(alpha=.7f),fontSize=10.sp)
                        Text(n.date.take(10),color=SportAccent,fontSize=9.sp)
                    }
                }
            }
        }
    }
}
