package com.lili8k.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionUpdateTest {
    @Test
    fun detectsHigherPatchAndMajorVersions() {
        assertTrue(isLiliVersionNewer("0.3.8", "0.3.7"))
        assertTrue(isLiliVersionNewer("1.0.0", "0.9.9"))
        assertTrue(isLiliVersionNewer("v0.4.0", "0.3.8"))
    }

    @Test
    fun doesNotOfferSameOrOlderVersion() {
        assertFalse(isLiliVersionNewer("0.3.8", "0.3.8"))
        assertFalse(isLiliVersionNewer("0.3.7", "0.3.8"))
    }
}
