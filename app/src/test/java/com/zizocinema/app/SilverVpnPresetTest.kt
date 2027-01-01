package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SilverVpnPresetTest {
    @Test
    fun presetContainsTheExactPortalAndNormalizedMac() {
        val seeded = ensureSilverVpnSubscription(emptyList())
        assertEquals(1, seeded.size)
        assertEquals(SILVERVPN_SUBSCRIPTION_NAME, seeded.single().name)
        assertEquals("STALKER", seeded.single().type)
        assertEquals(SILVERVPN_PORTAL_URL, seeded.single().server)
        assertEquals(SILVERVPN_MAC_ADDRESS, seeded.single().mac)
        assertTrue(isSilverVpnSubscription(seeded.single()))
    }

    @Test
    fun presetIsNotDuplicatedWhenAlreadySaved() {
        val existing = listOf(
            SavedSubscription("My Silver", "STALKER", "http://silvervpn.me:80/", "", "", "00-1a-79-e9-7f-28")
        )
        val result = ensureSilverVpnSubscription(existing)
        assertEquals(1, result.size)
        assertEquals(existing.single(), result.single())
    }

    @Test
    fun existingSubscriptionsArePreservedWhenPresetIsAdded() {
        val existing = listOf(
            SavedSubscription("Personal", "XTREAM", "https://example.test", "user", "secret", "")
        )
        val result = ensureSilverVpnSubscription(existing)
        assertEquals(2, result.size)
        assertEquals(existing.single(), result.first())
        assertTrue(isSilverVpnSubscription(result.last()))
    }

    @Test
    fun defaultOnlyActivatesWhenNoSubscriptionWasPreviouslySelected() {
        assertTrue(shouldActivateSilverVpn("", ""))
        assertFalse(shouldActivateSilverVpn("existing-key", ""))
        assertFalse(shouldActivateSilverVpn("", "https://existing.example"))
    }
}
