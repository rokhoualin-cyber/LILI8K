package com.lili8k.app

import org.junit.Assert.*
import org.junit.Test

class LiliSmartEngineTest {
    @Test fun understandsArabicSubscriptionRequest() {
        val intent = LiliSmartEngine.understand("عندي مشكل في الاشتراك")
        assertEquals(SmartArea.SUBSCRIPTIONS, intent.area)
        assertTrue(intent.confidence >= 0.9f)
    }

    @Test fun understandsFrenchPlayerRequest() {
        assertEquals(SmartArea.PLAYER, LiliSmartEngine.understand("Le lecteur coupe pendant la lecture").area)
    }

    @Test fun understandsAlgerianArabicSportAndKidsRequests() {
        assertEquals(SmartArea.SPORT, LiliSmartEngine.understand("وريني قنوات الرياضة").area)
        assertEquals(SmartArea.KIDS, LiliSmartEngine.understand("افتح قسم الأطفال").area)
    }

    @Test fun understandsIslamAndWorldRequests() {
        assertEquals(SmartArea.ISLAM, LiliSmartEngine.understand("أريد القرآن والصلاة").area)
        assertEquals(SmartArea.WORLD, LiliSmartEngine.understand("افتح قنوات مجانية").area)
    }

    @Test fun understandsCultureRequests() {
        assertEquals(SmartArea.CULTURE, LiliSmartEngine.understand("أريد كتب وموسيقى").area)
    }

    @Test fun diagnosesTemporaryServerErrorsAsRetryable() {
        val diagnostic = LiliSmartEngine.diagnoseNetworkError(503)
        assertTrue(diagnostic.retryable)
        assertTrue(diagnostic.explanation.contains("503"))
    }

    @Test fun diagnosesAuthenticationErrorsWithoutCallingThemExpired() {
        val diagnostic = LiliSmartEngine.diagnoseNetworkError(401)
        assertFalse(diagnostic.retryable)
        assertTrue(diagnostic.title.contains("Accès"))
    }

    @Test fun diagnosesProxyAuthenticationAsConfigurationIssue() {
        val diagnostic = LiliSmartEngine.diagnoseNetworkError(407)
        assertFalse(diagnostic.retryable)
        assertTrue(diagnostic.title.contains("proxy", ignoreCase = true))
        assertTrue(diagnostic.explanation.contains("expiration", ignoreCase = true))
    }

    @Test fun diagnosesHttpTimeoutAndTooEarlyAsRetryable() {
        assertTrue(LiliSmartEngine.diagnoseNetworkError(408).retryable)
        assertTrue(LiliSmartEngine.diagnoseNetworkError(425).retryable)
    }

    @Test fun ranksRecommendationsAndExcludesCompletedOrBlockedItems() {
        val items = listOf(
            SmartContent("1", "Action A", category = "Action", language = "French"),
            SmartContent("2", "Drama B", category = "Drama", language = "Arabic"),
            SmartContent("3", "Action C", category = "Action", language = "French", completed = true),
            SmartContent("4", "Action D", category = "Action", language = "French")
        )
        val ranked = LiliSmartEngine.recommend(items, SmartTaste(preferredCategories = setOf("Action"), preferredLanguages = setOf("French"), excludedIds = setOf("4")))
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
        assertEquals("2", LiliSmartEngine.searchCatalog(items, "planet earth").first().id)
        assertEquals(listOf("1"), LiliSmartEngine.searchCatalog(items, "blue planet").map { it.id })
        assertTrue(LiliSmartEngine.searchCatalog(items, "nothing matches").isEmpty())
    }
    @Test fun unknownExpiryIsNotBlocking() {
        assertFalse(LiliSmartEngine.subscriptionExpiryIsBlocking(null))
        assertFalse(LiliSmartEngine.subscriptionExpiryIsBlocking(0L))
        assertFalse(LiliSmartEngine.subscriptionExpiryIsBlocking(-1L))
        assertFalse(LiliSmartEngine.subscriptionExpiryIsBlocking(System.currentTimeMillis() - 86_400_000L))
    }
}
