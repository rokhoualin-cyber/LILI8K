package com.lili8k.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppNavigationTest {
    @Test fun pushesNestedScreensInOrder() {
        assertEquals(listOf("HOME", "SPORT", "SPORT LIVE"),
            pushAppRoute(listOf("HOME", "SPORT"), "SPORT LIVE"))
    }

    @Test fun doesNotDuplicateCurrentDestination() {
        assertEquals(listOf("HOME", "FILMS"), pushAppRoute(listOf("HOME", "FILMS"), "FILMS"))
    }

    @Test fun backReturnsToImmediatelyPreviousScreen() {
        assertEquals(listOf("HOME", "SPORT"), popAppRoute(listOf("HOME", "SPORT", "SPORT LIVE")))
    }

    @Test fun backAtHomeStaysAtHomeAndNeverRequestsExit() {
        assertEquals(listOf("HOME"), popAppRoute(listOf("HOME")))
        assertEquals(listOf("HOME"), popAppRoute(emptyList()))
    }
}
