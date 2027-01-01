package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MultiSubscriptionSourceTest {
    @Test
    fun sourceTagPreservesCredentialsForPlayback() {
        val source = BrowserSubscription(
            type = "XTREAM",
            server = "https://provider.example",
            username = "alice",
            password = "secret",
            mac = ""
        )
        val channel = M3uChannel("News", "https://cdn.example/live.ts", "Live", "")
        val tagged = source.tag(listOf(channel)).single()

        assertEquals("XTREAM", tagged.sourceType)
        assertEquals("https://provider.example", tagged.sourceServer)
        assertEquals("alice", tagged.sourceUsername)
        assertEquals("secret", tagged.sourcePassword)
        assertEquals("XTREAM", tagged.browserSource()?.type)
        assertEquals("secret", tagged.browserSource()?.password)
    }

    @Test
    fun sameStreamFromDifferentSubscriptionsKeepsDistinctSourceIdentity() {
        val channel = M3uChannel("News", "https://cdn.example/live.ts", "Live", "")
        val first = BrowserSubscription("XTREAM", "https://one.example", "user", "pass1", "").tag(listOf(channel)).single()
        val second = BrowserSubscription("XTREAM", "https://two.example", "user", "pass2", "").tag(listOf(channel)).single()

        assertNotEquals(browserChannelIdentity(first), browserChannelIdentity(second))
        assertNotEquals(first.browserSource()?.server, second.browserSource()?.server)
    }

    @Test
    fun legacyUntaggedChannelHasNoEmbeddedSource() {
        val channel = M3uChannel("News", "https://cdn.example/live.ts", "Live", "")
        assertNull(channel.browserSource())
    }

    @Test
    fun normalizedSourceIdentityIgnoresServerCaseAndTrailingSlash() {
        val channel = M3uChannel("News", "https://cdn.example/live.ts", "Live", "")
        val first = BrowserSubscription("XTREAM", "HTTPS://Provider.Example/", "alice", "secret", "").tag(listOf(channel)).single()
        val second = BrowserSubscription("xtream", "https://provider.example", "alice", "secret", "").tag(listOf(channel)).single()

        assertEquals(browserChannelIdentity(first), browserChannelIdentity(second))
    }
}
