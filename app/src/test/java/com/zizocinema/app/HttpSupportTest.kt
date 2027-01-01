package com.zizocinema.app

import java.net.URL
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpSupportTest {
    @Test fun sameOriginIncludesSchemeHostAndPort() {
        assertTrue(sameHttpOrigin(URL("https://example.com/path"), URL("https://example.com:443/next")))
        assertFalse(sameHttpOrigin(URL("https://example.com/path"), URL("http://example.com/path")))
        assertFalse(sameHttpOrigin(URL("https://example.com/path"), URL("https://example.com:8443/path")))
        assertFalse(sameHttpOrigin(URL("https://example.com/path"), URL("https://other.example/path")))
    }

    @Test fun playlistRedirectRejectsHttpsDowngrade() {
        assertFalse(M3uImporter.isSafePlaylistRedirect("https://example.com/list.m3u", "http://example.com/list.m3u"))
        assertFalse(M3uImporter.isSafePlaylistRedirect("https://example.com/list.m3u", "https://cdn.example.com/list.m3u"))
        assertFalse(M3uImporter.isSafePlaylistRedirect("http://example.com/list.m3u", "https://cdn.example.com/list.m3u"))
    }
}
