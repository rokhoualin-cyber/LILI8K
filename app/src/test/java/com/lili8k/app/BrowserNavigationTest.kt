package com.lili8k.app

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
}
