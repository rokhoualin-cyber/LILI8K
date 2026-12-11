package com.lili8k.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class InternetQrSession(val phoneToken:String,val tvSecret:String,val url:String)
internal data class InternetQrSubscription(val name:String,val type:String,val server:String,val username:String,val password:String,val mac:String)

internal object InternetQrRelayClient {
    private fun request(base:String,path:String,method:String,body:JSONObject?=null):JSONObject? {
        val c=(URL(base.trimEnd('/')+path).openConnection() as HttpURLConnection).apply {
            requestMethod=method; connectTimeout=8000; readTimeout=8000
            setRequestProperty("Accept","application/json"); setRequestProperty("Cache-Control","no-store")
            if(body!=null){doOutput=true;setRequestProperty("Content-Type","application/json; charset=utf-8")}
        }
        return try {
            if(body!=null)c.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}
            val code=c.responseCode
            val stream=if(code in 200..299)c.inputStream else c.errorStream
            val raw=stream?.bufferedReader(Charsets.UTF_8)?.use{it.readText()}.orEmpty()
            if(code==202)null else if(code !in 200..299)throw IllegalStateException(JSONObject(raw.ifBlank{"{}"}).optString("error","HTTP $code")) else JSONObject(raw)
        } finally { c.disconnect() }
    }
    fun createSession(base:String):InternetQrSession {
        val j=request(base,"/api/sessions","POST",JSONObject())?:error("Réponse vide du serveur.")
        val phone=j.optString("phoneToken"); val tv=j.optString("tvSecret"); val url=j.optString("url")
        require(phone.matches(Regex("[a-f0-9]{64}"))&&tv.matches(Regex("[a-f0-9]{64}"))&&url.startsWith("https://")){"Réponse de jumelage invalide."}
        return InternetQrSession(phone,tv,url)
    }
    fun takeSubscription(base:String,phone:String,tv:String):InternetQrSubscription? {
        val j=request(base,"/api/take","POST",JSONObject().put("phoneToken",phone).put("tvSecret",tv))?:return null
        val s=j.optJSONObject("subscription")?:return null
        return InternetQrSubscription(s.optString("name"),s.optString("type").uppercase(),s.optString("server"),s.optString("username"),s.optString("password"),s.optString("mac"))
    }
}
