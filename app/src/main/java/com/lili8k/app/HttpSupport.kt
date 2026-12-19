package com.lili8k.app
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
internal const val IPTV_USER_AGENT = "VLC/3.0.20 LibVLC/3.0.20"
private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
internal fun openWithRedirects(startUrl:String,maxRedirects:Int=5,allowCrossHost:Boolean=true,configure:HttpURLConnection.()->Unit):HttpURLConnection {
 var current=startUrl
 var redirects=0
 while(true){
  val connection=(URL(current).openConnection() as HttpURLConnection).apply { instanceFollowRedirects=false; configure() }
  val code=connection.responseCode
  if(code !in REDIRECT_CODES) return connection
  val location=connection.getHeaderField("Location"); connection.disconnect()
  if(location.isNullOrBlank()) throw IOException("Redirection invalide (HTTP $code) : adresse absente.")
  if(redirects>=maxRedirects) throw IOException("Trop de redirections (plus de $maxRedirects).")
  val from=URL(current); val target=URL(from,location)
  if(!target.protocol.equals("http",true)&&!target.protocol.equals("https",true)) throw IOException("Redirection refusée : seul HTTP/HTTPS est autorisé.")
  if(!allowCrossHost&&!target.host.equals(from.host,true)) throw IOException("Redirection vers un autre serveur : utilisez directement cette adresse.")
  current=target.toExternalForm(); redirects++
 }
}
