package com.zizocinema.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkConnectivityTest {
    @Test
    fun wifiConnectionIsRecognized() {
        assertTrue(isUsableInternetConnection(true, true, hasWifi = true, hasEthernet = false))
    }

    @Test
    fun ethernetConnectionIsRecognized() {
        assertTrue(isUsableInternetConnection(true, true, hasWifi = false, hasEthernet = true))
    }

    @Test
    fun mobileDataConnectionIsRecognized() {
        assertTrue(isUsableInternetConnection(
            hasInternetCapability = true,
            isValidated = true,
            hasWifi = false,
            hasEthernet = false,
            hasMobileData = true
        ))
    }

    @Test
    fun vpnConnectionWithValidatedInternetIsRecognized() {
        assertTrue(isUsableInternetConnection(
            hasInternetCapability = true, isValidated = true,
            hasWifi = false, hasEthernet = false, hasMobileData = false, hasVpn = true
        ))
    }

    @Test
    fun wifiWithoutInternetValidationIsDisconnected() {
        assertFalse(isUsableInternetConnection(
            hasInternetCapability = true,
            isValidated = false,
            hasWifi = true,
            hasEthernet = false
        ))
    }

    @Test
    fun networkWithoutInternetCapabilityIsDisconnected() {
        assertFalse(isUsableInternetConnection(
            hasInternetCapability = false,
            isValidated = true,
            hasWifi = true,
            hasEthernet = false
        ))
    }

    @Test
    fun noSupportedNetworkIsDisconnected() {
        assertFalse(isUsableInternetConnection(
            hasInternetCapability = false,
            isValidated = false,
            hasWifi = false,
            hasEthernet = false,
            hasMobileData = false
        ))
    }
}
