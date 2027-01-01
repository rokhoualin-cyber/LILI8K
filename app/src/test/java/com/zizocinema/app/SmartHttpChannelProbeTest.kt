package com.zizocinema.app

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Exercises the real HTTP probe against a local loopback server so connection success,
 * payload success and playback verification are tested together without an external provider.
 */
class SmartHttpChannelProbeTest {
    private data class Route(val status: Int, val contentType: String, val body: ByteArray)

    private lateinit var serverSocket: ServerSocket
    private val executor = Executors.newCachedThreadPool()
    private val routes = ConcurrentHashMap<String, Route>()
    private var base = ""
    private val tsBytes = ByteArray(376).also { it[0] = 0x47; it[188] = 0x47 }
    private val config = ChannelTestConfig(connectTimeoutMs = 3_000, readTimeoutMs = 3_000, maxRetries = 0)

    @Before fun setUp() {
        route("/live.ts", 200, "video/mp2t", tsBytes)
        route("/page.ts", 200, "text/html; charset=utf-8", "<html><body>login required</body></html>".toByteArray())
        route(
            "/master.m3u8", 200, "application/vnd.apple.mpegurl",
            "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1000\nmedia.m3u8\n".toByteArray()
        )
        route(
            "/media.m3u8", 200, "application/vnd.apple.mpegurl",
            "#EXTM3U\n#EXTINF:4,\nseg.ts\n#EXT-X-ENDLIST\n".toByteArray()
        )
        route("/seg.ts", 200, "video/mp2t", tsBytes)
        route(
            "/missing-seg.m3u8", 200, "application/vnd.apple.mpegurl",
            "#EXTM3U\n#EXTINF:4,\nmissing.ts\n#EXT-X-ENDLIST\n".toByteArray()
        )
        route(
            "/encrypted.m3u8", 200, "application/vnd.apple.mpegurl",
            "#EXTM3U\n#EXT-X-KEY:METHOD=AES-128,URI=\"key\"\n#EXTINF:4,\nenc.bin\n#EXT-X-ENDLIST\n".toByteArray()
        )
        route("/enc.bin", 200, "application/octet-stream", ByteArray(400) { 7 })
        route("/garbage.ts", 200, "application/octet-stream", ByteArray(64) { 1 })

        serverSocket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        executor.execute {
            while (!serverSocket.isClosed) {
                val socket = try {
                    serverSocket.accept()
                } catch (_: Exception) {
                    break
                }
                executor.execute { handle(socket) }
            }
        }
        base = "http://127.0.0.1:${serverSocket.localPort}"
    }

    @After fun tearDown() {
        runCatching { serverSocket.close() }
        executor.shutdownNow()
    }

    private fun route(path: String, status: Int, contentType: String, body: ByteArray) {
        routes[path] = Route(status, contentType, body)
    }

    private fun handle(socket: Socket) {
        socket.use { client ->
            try {
                client.soTimeout = 3_000
                val reader = client.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                val requestLine = reader.readLine() ?: return
                while (true) {
                    val header = reader.readLine() ?: break
                    if (header.isEmpty()) break
                }
                val path = requestLine.split(" ").getOrNull(1)?.substringBefore('?') ?: "/"
                val output = client.getOutputStream()
                val response = routes[path]
                if (response == null) {
                    val headers = "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                    output.write(headers.toByteArray(Charsets.ISO_8859_1))
                    output.flush()
                    return
                }
                val reason = if (response.status == 200) "OK" else "Error"
                val headers = "HTTP/1.1 ${response.status} $reason\r\n" +
                    "Content-Type: ${response.contentType}\r\n" +
                    "Content-Length: ${response.body.size}\r\n" +
                    "Connection: close\r\n\r\n"
                output.write(headers.toByteArray(Charsets.ISO_8859_1))
                output.write(response.body)
                output.flush()
            } catch (_: Exception) {
                // The probe may close a connection early after reading its sample.
            }
        }
    }

    @Test fun validatesPlayableTsAndHlsOnlyAfterPayloadAndSegmentChecks() = runBlocking {
        val live = SmartHttpChannelProbe.test("$base/live.ts", config)
        assertTrue(live.healthy)
        assertTrue(live.connected)
        assertTrue(live.playbackVerified)
        assertFalse(live.unverified)

        val hls = SmartHttpChannelProbe.test("$base/master.m3u8", config)
        assertTrue(hls.healthy)
        assertTrue(hls.connected)
        assertTrue(hls.playbackVerified)

        val media = SmartHttpChannelProbe.test("$base/media.m3u8", config)
        assertTrue(media.healthy)
        assertTrue(media.playbackVerified)
    }

    @Test fun htmlAndBrokenHlsSegmentsAreFailuresNotWorking() = runBlocking {
        val page = SmartHttpChannelProbe.test("$base/page.ts", config)
        assertFalse(page.healthy)
        assertTrue(page.connected)
        assertFalse(page.playbackVerified)
        assertFalse(page.unverified)

        val missing = SmartHttpChannelProbe.test("$base/missing-seg.m3u8", config)
        assertFalse(missing.healthy)
        assertTrue(missing.connected)
        assertFalse(missing.playbackVerified)

        val notFound = SmartHttpChannelProbe.test("$base/notfound.ts", config)
        assertFalse(notFound.healthy)
        assertFalse(notFound.connected)
        assertFalse(notFound.playbackVerified)
        assertEquals(404, notFound.httpCode)
    }

    @Test fun unknownAndEncryptedPayloadsRemainUnverifiedNotWorking() = runBlocking {
        val garbage = SmartHttpChannelProbe.test("$base/garbage.ts", config)
        assertFalse(garbage.healthy)
        assertTrue(garbage.connected)
        assertTrue(garbage.unverified)
        assertFalse(garbage.playbackVerified)

        val encrypted = SmartHttpChannelProbe.test("$base/encrypted.m3u8", config)
        assertFalse(encrypted.healthy)
        assertTrue(encrypted.connected)
        assertTrue(encrypted.unverified)
        assertFalse(encrypted.playbackVerified)
    }

    @Test fun validatorNeverLabelsConnectionOnlyResponsesAsWorking() = runBlocking {
        val channels = listOf(
            M3uChannel("Live", "$base/live.ts", "News", ""),
            M3uChannel("HTML", "$base/page.ts", "News", ""),
            M3uChannel("Garbage", "$base/garbage.ts", "News", ""),
            M3uChannel("Encrypted", "$base/encrypted.m3u8", "News", "")
        )
        val reports = SmartChannelValidator.validate(channels, config)
        assertEquals(
            listOf(ChannelHealth.WORKING, ChannelHealth.FAILED, ChannelHealth.UNVERIFIED, ChannelHealth.UNVERIFIED),
            reports.map { it.health }
        )
        assertEquals(1, reports.count { it.health == ChannelHealth.WORKING })
        assertEquals(4, reports.size)
    }
}
