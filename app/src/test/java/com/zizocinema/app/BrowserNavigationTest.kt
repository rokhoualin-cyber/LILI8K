package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserNavigationTest {
    @Test
    fun movesSelectionDownAndUpWithinBounds() {
        assertEquals(0, moveBrowserSelection(-1, 1, 5))
        assertEquals(1, moveBrowserSelection(0, 1, 5))
        assertEquals(3, moveBrowserSelection(4, -1, 5))
        assertEquals(4, moveBrowserSelection(4, 1, 5))
        assertEquals(0, moveBrowserSelection(0, -1, 5))
    }

    @Test
    fun handlesEmptyAndUninitializedLists() {
        assertEquals(-1, moveBrowserSelection(-1, 1, 0))
        assertEquals(4, moveBrowserSelection(-1, -1, 5))
        assertEquals(0, moveBrowserSelection(99, 1, 5))
    }
    @Test
    fun playbackHistoryKeysAreStableAndCollisionResistant() {
        val first = playbackPositionStorageKey("https://provider.example/movie/1")
        assertEquals(first, playbackPositionStorageKey("https://provider.example/movie/1"))
        org.junit.Assert.assertNotEquals(
            first,
            playbackPositionStorageKey("https://provider.example/movie/2")
        )
        org.junit.Assert.assertTrue(first.startsWith("position_v2_"))
    }

    @Test
    fun favoriteKeysStoreOnlyStableSha256Fingerprints() {
        val url = "https://provider.example/live/user/password/123"
        val key = favoriteKey(url)
        assertEquals(64, key.length)
        org.junit.Assert.assertTrue(key.matches(Regex("[0-9a-f]{64}")))
        assertEquals(key, favoriteKey(url))
        org.junit.Assert.assertNotEquals(key, favoriteKey(url + "/other"))
    }


    @Test
    fun networkStatusSupportsWifiAndWiredEthernet() {
        assertEquals(true, isSupportedNetworkConnected(hasWifi = true, hasEthernet = false))
        assertEquals(true, isSupportedNetworkConnected(hasWifi = false, hasEthernet = true))
        assertEquals(false, isSupportedNetworkConnected(hasWifi = false, hasEthernet = false))
    }

}
