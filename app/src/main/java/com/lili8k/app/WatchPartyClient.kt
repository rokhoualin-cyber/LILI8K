package com.lili8k.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class WatchPartyCredentials(val roomCode: String, val token: String)
internal data class WatchPartyPlaybackState(
    val title: String,
    val mediaKey: String,
    val positionMs: Long,
    val isPlaying: Boolean,
    val updatedAt: Long,
    val role: String
)

internal object WatchPartyClient {
    private const val BASE_URL = "https://lili8k-subscription-relay.rokhoualin.workers.dev"

    private suspend fun post(path: String, payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 12_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val result = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException(result.optString("error").ifBlank { "خدمة المشاهدة الجماعية غير متاحة." })
            }
            result
        } finally {
            connection.disconnect()
        }
    }

    suspend fun create(title: String, mediaKey: String): WatchPartyCredentials {
        val result = post("/api/watch/create", JSONObject()
            .put("title", title.take(180))
            .put("mediaKey", mediaKey.take(256)))
        return WatchPartyCredentials(result.getString("roomCode"), result.getString("token"))
    }

    suspend fun join(roomCode: String, displayName: String = "ضيف"): WatchPartyCredentials {
        val result = post("/api/watch/join", JSONObject()
            .put("roomCode", roomCode.trim().uppercase())
            .put("displayName", displayName.take(40)))
        return WatchPartyCredentials(result.getString("roomCode"), result.getString("token"))
    }

    suspend fun poll(credentials: WatchPartyCredentials): WatchPartyPlaybackState {
        val result = post("/api/watch/poll", JSONObject()
            .put("roomCode", credentials.roomCode)
            .put("token", credentials.token))
        return WatchPartyPlaybackState(
            title = result.optString("title"),
            mediaKey = result.optString("mediaKey"),
            positionMs = result.optLong("positionMs"),
            isPlaying = result.optBoolean("isPlaying"),
            updatedAt = result.optLong("updatedAt"),
            role = result.optString("role")
        )
    }

    suspend fun update(credentials: WatchPartyCredentials, title: String, mediaKey: String, positionMs: Long, isPlaying: Boolean) {
        post("/api/watch/update", JSONObject()
            .put("roomCode", credentials.roomCode)
            .put("token", credentials.token)
            .put("title", title.take(180))
            .put("mediaKey", mediaKey.take(256))
            .put("positionMs", positionMs.coerceAtLeast(0))
            .put("isPlaying", isPlaying))
    }

    suspend fun leave(credentials: WatchPartyCredentials) {
        post("/api/watch/leave", JSONObject()
            .put("roomCode", credentials.roomCode)
            .put("token", credentials.token))
    }
}
