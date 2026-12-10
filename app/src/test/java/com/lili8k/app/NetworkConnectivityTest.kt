package com.lili8k.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkConnectivityTest {
    @Test
    fun wifiConnectionIsRecognized() {
        assertTrue(isSupportedNetworkConnected(hasWifi = true, hasEthernet = false))
    }

    @Test
    fun ethernetConnectionIsRecognized() {
        assertTrue(isSupportedNetworkConnected(hasWifi = false, hasEthernet = true))
    }

    @Test
    fun mobileDataConnectionIsRecognized() {
        assertTrue(isSupportedNetworkConnected(
            hasWifi = false,
            hasEthernet = false,
            hasMobileData = true
        ))
    }

    @Test
    fun noSupportedNetworkIsDisconnected() {
        assertFalse(isSupportedNetworkConnected(
            hasWifi = false,
            hasEthernet = false,
            hasMobileData = false
        ))
    }
}
