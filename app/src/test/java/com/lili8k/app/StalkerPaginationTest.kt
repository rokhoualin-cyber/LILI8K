package com.lili8k.app

import org.json.JSONArray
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
    fun buildsStableIdentityFromChannelIdentifiers() {
        val page = JSONArray("""[{"id":"12"},{"cmd":"ffmpeg http://stream"},{"name":"Fallback"}]""")
        assertTrue(stalkerPageIdentity(page) == "12|ffmpeg http://stream|Fallback")
    }
}
