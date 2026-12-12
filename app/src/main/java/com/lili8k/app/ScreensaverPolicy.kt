package com.lili8k.app

/**
 * Screensaver is allowed only after one minute of inactivity outside intro and playback.
 * Keep this policy pure so playback/inactivity edge cases stay covered by unit tests.
 */
internal fun shouldShowLiliScreensaver(
    intro: Boolean,
    playbackActive: Boolean,
    idleMillis: Long,
    inactivityThresholdMillis: Long = 60_000L
): Boolean = !intro && !playbackActive && idleMillis >= inactivityThresholdMillis
