package com.lili8k.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StalkerPaginationTest {
    @Test
    fun supportsCommonStalkerPortalEndpointVariants() {
        assertTrue(stalkerEndpointCandidates("http://portal.example/c/").contains("http://portal.example/c/server/load.php"))
        assertTrue(stalkerEndpointCandidates("http://portal.example/stalker_portal/").contains("http://portal.example/stalker_portal/server/load.php"))
        assertTrue(stalkerEndpointCandidates("http://portal.example/load.php").single() == "http://portal.example/load.php")
    }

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

}
