package com.zizocinema.app

internal const val SILVERVPN_PORTAL_URL = "http://Silvervpn.me:80"
internal const val SILVERVPN_MAC_ADDRESS = "00:1A:79:E9:7F:28"
internal const val SILVERVPN_SUBSCRIPTION_NAME = "SilverVPN"
internal const val SILVERVPN_SEED_PREF_KEY = "silvervpn_stalker_seeded_v1"

internal fun isSilverVpnSubscription(item: SavedSubscription): Boolean =
    item.type.equals("STALKER", ignoreCase = true) &&
        ensureUrlScheme(item.server).trimEnd('/').equals(SILVERVPN_PORTAL_URL, ignoreCase = true) &&
        normalizeMacAddress(item.mac) == SILVERVPN_MAC_ADDRESS

internal fun ensureSilverVpnSubscription(existing: List<SavedSubscription>): List<SavedSubscription> {
    if (existing.any(::isSilverVpnSubscription)) return existing
    return existing + SavedSubscription(
        name = SILVERVPN_SUBSCRIPTION_NAME,
        type = "STALKER",
        server = SILVERVPN_PORTAL_URL,
        username = "",
        password = "",
        mac = SILVERVPN_MAC_ADDRESS
    )
}

internal fun shouldActivateSilverVpn(activeSubscriptionKey: String, activeServer: String): Boolean =
    activeSubscriptionKey.isBlank() && activeServer.isBlank()
