package com.zizocinema.app
import java.net.URL
import java.net.URLDecoder
internal data class NormalizedSubscription(val server:String,val username:String,val password:String,val mac:String)
private val XTREAM_PATH_SUFFIXES=listOf("/player_api.php","/get.php","/panel_api.php","/xmltv.php","/enigma2.php","/c")
internal fun ensureUrlScheme(raw:String):String {
 val value=raw.trim().trim('"','<','>').trim()
 if(value.isEmpty()) return value
 return if(value.contains("://")) value else "http://$value"
}
private fun queryParameters(url:String):Map<String,String>{
 val query=url.substringAfter('?',"").substringBefore('#')
 if(query.isEmpty()) return emptyMap()
 return query.split('&').mapNotNull { part ->
  val key=part.substringBefore('=',"").trim()
  if(key.isEmpty()) return@mapNotNull null
  val value=runCatching { URLDecoder.decode(part.substringAfter('=',""),Charsets.UTF_8.name()) }.getOrDefault(part.substringAfter('=',""))
  key.lowercase() to value
 }.toMap()
}
internal fun xtreamBaseUrl(server:String):String {
 val value=ensureUrlScheme(server)
 val withoutQuery=value.substringBefore('?').substringBefore('#').trimEnd('/')
 val lower=withoutQuery.lowercase()
 for(suffix in XTREAM_PATH_SUFFIXES) if(lower.endsWith(suffix)) return withoutQuery.dropLast(suffix.length).trimEnd('/')
 return withoutQuery
}
internal fun normalizeMacAddress(raw:String):String {
 val compact=raw.trim().replace(":","").replace("-","").replace(" ","").uppercase()
 return if(compact.length==12&&compact.all { it in '0'..'9'||it in 'A'..'F' }) compact.chunked(2).joinToString(":")
 else raw.trim().replace('-',':').uppercase()
}
internal fun normalizeSubscriptionInput(type:String,server:String,username:String,password:String,mac:String):NormalizedSubscription=when(type.uppercase()){
 "XTREAM"->{ val full=ensureUrlScheme(server); val params=queryParameters(full)
  NormalizedSubscription(xtreamBaseUrl(full),username.trim().ifBlank{params["username"].orEmpty().trim()},password.ifBlank{params["password"].orEmpty()},"")
 }
 "STALKER"->NormalizedSubscription(ensureUrlScheme(server).trimEnd('/'),"","",normalizeMacAddress(mac))
 else->NormalizedSubscription(ensureUrlScheme(server),"","","")
}
internal fun isUsableHttpUrl(value:String):Boolean=runCatching { val url=URL(value); (url.protocol.equals("http",true)||url.protocol.equals("https",true))&&url.host.isNotBlank() }.getOrDefault(false)
