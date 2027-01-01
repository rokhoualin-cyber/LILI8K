package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubscriptionInputTest {
    @Test fun addsMissingScheme() {
        assertEquals("http://example.com:8080/list.m3u", ensureUrlScheme(" example.com:8080/list.m3u "))
    }
    @Test fun extractsXtreamCredentialsFromGetPhp() {
        val fixed = normalizeSubscriptionInput("XTREAM","tv.example.com:8080/get.php?username=bob&password=p%40ss&type=m3u_plus","","","")
        assertEquals("http://tv.example.com:8080",fixed.server)
        assertEquals("bob",fixed.username)
        assertEquals("p@ss",fixed.password)
        assertNull(validateSubscriptionFields("XTREAM","Compte",fixed.server,fixed.username,fixed.password,fixed.mac))
    }
    @Test fun explicitXtreamFieldsWin() {
        val fixed = normalizeSubscriptionInput("XTREAM","http://tv.example.com/player_api.php?username=a&password=b","typed","secret","")
        assertEquals("http://tv.example.com",fixed.server)
        assertEquals("typed",fixed.username)
        assertEquals("secret",fixed.password)
    }
    @Test fun reducesXtreamPathsToBaseUrl() {
        assertEquals("http://host:80",xtreamBaseUrl("http://host:80/"))
        assertEquals("http://host/panel",xtreamBaseUrl("http://host/panel/c/"))
        assertEquals("http://host",xtreamBaseUrl("host/player_api.php?username=u&password=p"))
    }
    @Test fun normalizesMacFormats() {
        assertEquals("00:1A:79:12:34:56",normalizeMacAddress("00-1a-79-12-34-56"))
        assertEquals("00:1A:79:12:34:56",normalizeMacAddress("001a79123456"))
        assertEquals("00:1A:79:12:34:56",normalizeMacAddress(" 00:1a:79:12:34:56 "))
    }
}
