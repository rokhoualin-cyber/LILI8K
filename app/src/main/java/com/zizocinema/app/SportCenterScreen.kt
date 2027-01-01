package com.zizocinema.app

import android.content.Intent
import android.net.Uri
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

private val SportBg = ZizoColors.Obsidian
private val SportAccent = ZizoColors.ChampagneGold
private val SportText = ZizoColors.IvoryText
private data class SportMatch(val id:String,val league:String,val home:String,val away:String,val hs:String,val ascore:String,val date:String,val status:String,val state:String)
private data class SportNews(val title:String,val summary:String,val date:String,val url:String)

private fun sportJson(url:String):JSONObject {
    val c=URL(url).openConnection() as HttpURLConnection
    c.connectTimeout=12000; c.readTimeout=15000
    c.setRequestProperty("Accept","application/json")
    c.setRequestProperty("User-Agent","Zizo Cinéma-Android/0.3")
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

@Composable
fun SportCenterScreen(onBack:()->Unit, onOpenSportDocs:()->Unit = {}) {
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
    fun refresh() {
        loading=true; error=""
        val selectedLeague=league; val selectedTab=tab
        scope.launch {
            try {
                if(selectedTab=="MATCHS") {
                    val result=withContext(Dispatchers.IO){loadSportMatches(selectedLeague)}
                    if(league==selectedLeague && tab==selectedTab) matches=result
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
    ZizoBackdrop(drawableRes = R.drawable.img_bg_3d_emerald, imageAlpha = 0.68f) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(22.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("‹ RETOUR",color=SportAccent,fontFamily=ZizoFonts.Display,fontSize=12.sp,fontWeight=FontWeight.Bold,modifier=Modifier.clickable{onBack()}.padding(8.dp))
            Spacer(Modifier.width(12.dp))
            ZizoBrandEmblem(size=32.dp,ringWidth=1.dp)
            Spacer(Modifier.width(10.dp))
            Text("CENTRE SPORTIF",color=SportText,fontFamily=ZizoFonts.Display,fontSize=19.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)
            Spacer(Modifier.weight(1f))
            Text("DOC. SPORT",color=SportAccent,fontFamily=ZizoFonts.Display,fontSize=9.sp,fontWeight=FontWeight.Bold,
                modifier=Modifier.clickable{onOpenSportDocs()}.padding(7.dp))
            Text("↻",color=SportAccent,fontSize=24.sp,modifier=Modifier.clickable{refresh()}.padding(8.dp))
        }
        Text("Scores, calendrier et actualités du football",color=ZizoColors.MutedSlate,fontSize=12.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("MATCHS","ACTUALITÉS").forEach { v ->
                val active=tab==v
                Box(Modifier.clip(RoundedCornerShape(18.dp)).background(if(active)SportAccent.copy(alpha=.18f) else Color.White.copy(alpha=.05f))
                    .border(1.dp,if(active)SportAccent else Color.White.copy(alpha=.15f),RoundedCornerShape(18.dp))
                    .clickable{tab=v}.padding(horizontal=15.dp,vertical=9.dp)) {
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
                    .clickable{league=id}.padding(horizontal=8.dp,vertical=8.dp)) {
                    Text(name,color=if(active)SportAccent else SportText.copy(alpha=.8f),fontSize=8.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
        Text(if(updated.isBlank())"Données ESPN" else "Mis à jour à $updated · Actualisation automatique toutes les 5 min",color=SportText.copy(alpha=.5f),fontSize=9.sp)
        Spacer(Modifier.height(8.dp))
        when {
            loading && (if(tab=="MATCHS")matches.isEmpty() else news.isEmpty()) -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator(color=SportAccent)}
            error.isNotBlank() && (if(tab=="MATCHS")matches.isEmpty() else news.isEmpty()) -> Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Text(error,color=SportText,fontSize=12.sp);Text("RÉESSAYER",color=SportAccent,modifier=Modifier.clickable{refresh()}.padding(12.dp))}
            tab=="MATCHS" && matches.isEmpty() -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text("Aucun match disponible pour cette compétition.",color=SportText.copy(alpha=.7f),fontSize=12.sp)}
            tab=="ACTUALITÉS" && news.isEmpty() -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text("Aucune actualité disponible.",color=SportText.copy(alpha=.7f),fontSize=12.sp)}
            tab=="MATCHS" -> LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                items(matches,key={it.id}) { m ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ZizoColors.GlassSurface).border(1.dp,ZizoColors.GlassBorder,RoundedCornerShape(16.dp)).padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            Text(m.league,color=SportAccent,fontFamily=ZizoFonts.Display,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=0.8.sp)
                            Text(if(m.state=="in")"EN DIRECT" else m.status.ifBlank{sportDate(m.date)},color=if(m.state=="in")ZizoColors.EmeraldLive else ZizoColors.SilverText,fontSize=9.sp,fontWeight=FontWeight.Bold)
                        }
                        Spacer(Modifier.height(7.dp))
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Text(m.home,color=SportText,fontSize=12.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f),maxLines=2)
                            Text(m.hs,color=ZizoColors.ChampagneBright,fontFamily=ZizoFonts.Display,fontSize=20.sp,fontWeight=FontWeight.Black)
                            Text(" - ",color=ZizoColors.MutedSlate)
                            Text(m.ascore,color=ZizoColors.ChampagneBright,fontFamily=ZizoFonts.Display,fontSize=20.sp,fontWeight=FontWeight.Black)
                            Text(m.away,color=SportText,fontSize=12.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f),maxLines=2,textAlign=androidx.compose.ui.text.style.TextAlign.End)
                        }
                        Text(sportDate(m.date),color=ZizoColors.MutedSlate,fontSize=9.sp)
                    }
                }
            }
            else -> LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                items(news,key={it.url+it.title}) { n ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ZizoColors.GlassSurface)
                        .border(1.dp,ZizoColors.GlassBorder,RoundedCornerShape(16.dp))
                        .clickable{if(n.url.isNotBlank())runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(n.url)))}}.padding(14.dp)) {
                        Text(n.title,color=SportText,fontSize=13.sp,fontWeight=FontWeight.Bold)
                        if(n.summary.isNotBlank())Text(n.summary,color=ZizoColors.SilverText.copy(alpha=.8f),fontSize=10.sp)
                        Text(n.date.take(10),color=SportAccent,fontFamily=ZizoFonts.Display,fontSize=9.sp,fontWeight=FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    }
}
