package com.lili8k.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreensaverPolicyTest {
    @Test fun doesNotShowDuringIntro() {
        assertFalse(shouldShowLiliScreensaver(intro = true, playbackActive = false, idleMillis = 120_000L))
    }

    @Test fun doesNotShowDuringPlaybackEvenAfterLongInactivity() {
        assertFalse(shouldShowLiliScreensaver(intro = false, playbackActive = true, idleMillis = 600_000L))
    }

    @Test fun waitsUntilOneMinuteOfInactivity() {
        assertFalse(shouldShowLiliScreensaver(intro = false, playbackActive = false, idleMillis = 59_999L))
        assertTrue(shouldShowLiliScreensaver(intro = false, playbackActive = false, idleMillis = 60_000L))
    }

    @Test fun doesNotShowWhenActivityIsUnavailable() {
        assertFalse(shouldShowLiliScreensaver(intro = false, playbackActive = false, idleMillis = 0L))
    }
    @Test fun screensaverHasItsOwnWallpaperCatalogue() {
        assertTrue(lili8kScreensaverBackgroundImages().isNotEmpty())
        assertFalse(lili8kScreensaverBackgroundImages() == lili8kHomeBackgroundImages())
    }

}
