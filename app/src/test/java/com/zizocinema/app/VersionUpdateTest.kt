package com.zizocinema.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionUpdateTest {
    @Test
    fun detectsHigherPatchAndMajorVersions() {
        assertTrue(isZizoVersionNewer("0.3.8", "0.3.7"))
        assertTrue(isZizoVersionNewer("1.0.0", "0.9.9"))
        assertTrue(isZizoVersionNewer("v0.4.0", "0.3.8"))
    }

    @Test
    fun doesNotOfferSameOrOlderVersion() {
        assertFalse(isZizoVersionNewer("0.3.8", "0.3.8"))
        assertFalse(isZizoVersionNewer("0.3.7", "0.3.8"))
    }
}
