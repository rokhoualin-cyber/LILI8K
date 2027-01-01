package com.zizocinema.app

import org.junit.Assert.*
import org.junit.Test

class ZizoSmartEngineTest {
    @Test fun understandsArabicSubscriptionRequest() {
        val intent = ZizoSmartEngine.understand("عندي مشكل في الاشتراك")
        assertEquals(SmartArea.SUBSCRIPTIONS, intent.area)
        assertTrue(intent.confidence >= 0.9f)
    }

    @Test fun understandsFrenchPlayerRequest() {
        assertEquals(SmartArea.PLAYER, ZizoSmartEngine.understand("Le lecteur coupe pendant la lecture").area)
    }

    @Test fun understandsAlgerianArabicSportAndKidsRequests() {
        assertEquals(SmartArea.SPORT, ZizoSmartEngine.understand("وريني قنوات الرياضة").area)
        assertEquals(SmartArea.KIDS, ZizoSmartEngine.understand("افتح قسم الأطفال").area)
    }

    @Test fun understandsIslamAndWorldRequests() {
        assertEquals(SmartArea.ISLAM, ZizoSmartEngine.understand("أريد القرآن والصلاة").area)
        assertEquals(SmartArea.WORLD, ZizoSmartEngine.understand("افتح قنوات مجانية").area)
    }

    @Test fun understandsCultureRequests() {
        assertEquals(SmartArea.CULTURE, ZizoSmartEngine.understand("أريد كتب وموسيقى").area)
    }

    @Test fun diagnosesTemporaryServerErrorsAsRetryable() {
        val diagnostic = ZizoSmartEngine.diagnoseNetworkError(503)
        assertTrue(diagnostic.retryable)
        assertTrue(diagnostic.explanation.contains("503"))
    }

    @Test fun diagnosesAuthenticationErrorsWithoutCallingThemExpired() {
        val diagnostic = ZizoSmartEngine.diagnoseNetworkError(401)
        assertFalse(diagnostic.retryable)
        assertTrue(diagnostic.title.contains("Accès"))
    }

    @Test fun diagnosesProxyAuthenticationAsConfigurationIssue() {
        val diagnostic = ZizoSmartEngine.diagnoseNetworkError(407)
        assertFalse(diagnostic.retryable)
        assertTrue(diagnostic.title.contains("proxy", ignoreCase = true))
        assertTrue(diagnostic.explanation.contains("expiration", ignoreCase = true))
    }

    @Test fun diagnosesHttpTimeoutAndTooEarlyAsRetryable() {
        assertTrue(ZizoSmartEngine.diagnoseNetworkError(408).retryable)
        assertTrue(ZizoSmartEngine.diagnoseNetworkError(425).retryable)
    }

    @Test fun ranksRecommendationsAndExcludesCompletedOrBlockedItems() {
        val items = listOf(
            SmartContent("1", "Action A", category = "Action", language = "French"),
            SmartContent("2", "Drama B", category = "Drama", language = "Arabic"),
            SmartContent("3", "Action C", category = "Action", language = "French", completed = true),
            SmartContent("4", "Action D", category = "Action", language = "French")
        )
        val ranked = ZizoSmartEngine.recommend(items, SmartTaste(preferredCategories = setOf("Action"), preferredLanguages = setOf("French"), excludedIds = setOf("4")))
        assertEquals(listOf("1", "2"), ranked.map { it.id })
        assertFalse(ranked.any { it.id == "3" || it.id == "4" })
    }

    @Test fun searchesCatalogByExactPrefixAndAllTitleTokens() {
        val items = listOf(
            SmartContent("1", "The Blue Planet"),
            SmartContent("2", "Planet Earth"),
            SmartContent("3", "Blue City"),
            SmartContent("4", "Comedy Night")
        )
        assertEquals("2", ZizoSmartEngine.searchCatalog(items, "planet earth").first().id)
        assertEquals(listOf("1"), ZizoSmartEngine.searchCatalog(items, "blue planet").map { it.id })
        assertTrue(ZizoSmartEngine.searchCatalog(items, "nothing matches").isEmpty())
    }
    @Test fun unknownExpiryIsNotBlocking() {
        assertFalse(ZizoSmartEngine.subscriptionExpiryIsBlocking(null))
        assertFalse(ZizoSmartEngine.subscriptionExpiryIsBlocking(0L))
        assertFalse(ZizoSmartEngine.subscriptionExpiryIsBlocking(-1L))
        assertFalse(ZizoSmartEngine.subscriptionExpiryIsBlocking(System.currentTimeMillis() - 86_400_000L))
    }
}
