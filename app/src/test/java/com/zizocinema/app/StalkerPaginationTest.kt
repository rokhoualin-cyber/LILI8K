package com.zizocinema.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StalkerPaginationTest {
    @Test
    fun stopsWhenPortalRepeatsAnEarlierPage() {
        val seen = setOf("101|102")
        assertTrue(isRepeatedStalkerPage(2, "101|102", seen))
    }

    @Test
    fun allowsNewPagesAndFirstPage() {
        val seen = setOf("101|102")
        assertFalse(isRepeatedStalkerPage(2, "103|104", seen))
        assertFalse(isRepeatedStalkerPage(1, "101|102", seen))
        assertFalse(isRepeatedStalkerPage(2, "", seen))
    }

    @Test
    fun supportsCataloguesBeyondOneHundredPages() {
        assertTrue(calculateStalkerPageCount(10_100, 100) == 101)
        assertTrue(calculateStalkerPageCount(1_000_000, 1) == 1_000_000)
    }

    @Test
    fun pageCountUsesLongArithmeticAndHandlesInvalidPageSize() {
        assertTrue(calculateStalkerPageCount(Int.MAX_VALUE, 1) == Int.MAX_VALUE)
        assertTrue(calculateStalkerPageCount(10, 0) == 10)
        assertTrue(calculateStalkerPageCount(0, 20) == 1)
    }

    @Test
    fun buildsStableIdentityFromChannelIdentifiers() {
        val identifiers = listOf("12", "ffmpeg http://stream", "Fallback")
        assertTrue(stalkerPageIdentity(identifiers) == "2:12;20:ffmpeg http://stream;8:Fallback;")
    }
    @Test
    fun pageIdentityDoesNotCollideWhenIdentifiersContainSeparators() {
        val first = stalkerPageIdentity(listOf("a|b", "c"))
        val second = stalkerPageIdentity(listOf("a", "b|c"))
        assertFalse(first == second)
        assertTrue(first == stalkerPageIdentity(listOf("a|b", "c")))
    }

    @Test
    fun pageIdentityDistinguishesEmptyAndAdjacentIdentifiers() {
        assertFalse(
            stalkerPageIdentity(listOf("", "12")) ==
                stalkerPageIdentity(listOf("1", "2"))
        )
    }


    @Test
    fun buildsStalkerApiEndpointForRootAndKnownPortalPaths() {
        assertTrue(stalkerApiEndpoint("http://Silvervpn.me:80") == "http://Silvervpn.me:80/server/load.php")
        assertTrue(stalkerApiEndpoint("http://portal.example/c/") == "http://portal.example/server/load.php")
        assertTrue(stalkerApiEndpoint("http://portal.example/custom/load.php") == "http://portal.example/custom/load.php")
    }

    @Test
    fun buildsMagRefererAndNormalizesMacForHeaders() {
        assertTrue(stalkerRefererUrl("http://Silvervpn.me:80") == "http://Silvervpn.me:80/c/")
        assertTrue(stalkerRefererUrl("http://portal.example/c/") == "http://portal.example/c/")
        assertTrue(normalizeMacAddress("00-1a-79-e9-7f-28") == "00:1A:79:E9:7F:28")
    }
    @Test
    fun offersStandardStalkerEndpointsWithoutDuplicates() {
        assertTrue(stalkerApiEndpoints("http://Silvervpn.me:80") == listOf(
            "http://Silvervpn.me:80/server/load.php",
            "http://Silvervpn.me:80/portal.php",
            "http://Silvervpn.me:80/c/portal.php"
        ))
        assertTrue(stalkerApiEndpoints("http://portal.example/c/") == listOf(
            "http://portal.example/server/load.php",
            "http://portal.example/portal.php",
            "http://portal.example/c/portal.php"
        ))
    }

    @Test
    fun onlyRouteNotFoundAndInvalidJsonAllowEndpointFallback() {
        assertTrue(isStalkerRouteFallbackError(TransientHttpStatusException(404, "not found")))
        assertTrue(isStalkerRouteFallbackError(TransientHttpStatusException(405, "method")))
        assertTrue(isStalkerRouteFallbackError(IllegalStateException("Réponse JSON Stalker invalide.")))
        assertFalse(isStalkerRouteFallbackError(TransientHttpStatusException(401, "unauthorized")))
        assertFalse(isStalkerRouteFallbackError(TransientHttpStatusException(403, "forbidden")))
        assertFalse(isStalkerRouteFallbackError(IllegalStateException("other failure")))
    }

}
