package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZizoDesignSystemTest {
    @Test
    fun wallpaperGalleryAndBackgroundPalettesStayInSync() {
        val palettes = zizoBackgroundPalettes()
        assertEquals(ZizoWallpapers.gallery.size, palettes.size)
        assertTrue(palettes.all { it.size == 3 })
    }

    @Test
    fun wallpaperLookupWrapsAroundSafely() {
        val gallery = ZizoWallpapers.gallery
        assertEquals(gallery[0], ZizoWallpapers.at(0))
        assertEquals(gallery[1], ZizoWallpapers.at(gallery.size + 1))
        assertEquals(gallery.last(), ZizoWallpapers.at(-1))
    }

    @Test
    fun updaterTargetsLili8kRepository() {
        assertTrue(ZIZO_UPDATE_API_URL.startsWith("https://api.github.com/repos/rokhoualin-cyber/LILI8K/"))
        assertTrue(ZIZO_UPDATE_API_URL.endsWith("/releases/latest"))
        assertTrue(!ZIZO_UPDATE_API_URL.contains(" "))
    }
}
