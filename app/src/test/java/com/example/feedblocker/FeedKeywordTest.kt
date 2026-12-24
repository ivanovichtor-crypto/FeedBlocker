package com.example.feedblocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class FeedKeywordTest {
    @Test
    fun tiktokListsKeepRussianAndAddEnglishLabels() {
        assertEquals(listOf("Рекомендации", "For You"), FeedKeywords.tiktokRecommendations)
        assertEquals(listOf("Друзья", "Friends"), FeedKeywords.tiktokFriends)
    }

    @Test
    fun matchingIsCaseInsensitiveForRussianAndEnglishKeywords() {
        // Same containment + ignoreCase semantics as findAccessibilityNodeInfosByText.
        fun matches(nodeText: String, keywords: List<String>) =
            keywords.any { nodeText.contains(it, ignoreCase = true) }

        val keywords = FeedKeywords.tiktokRecommendations + FeedKeywords.tiktokFriends
        for (label in keywords) {
            for (variant in listOf(label, label.lowercase(Locale.ROOT), label.uppercase(Locale.ROOT))) {
                assertTrue(variant, matches(variant, keywords))
            }
        }
        assertTrue(matches("for you", FeedKeywords.tiktokRecommendations))
        assertTrue(matches("FRIENDS · 2", FeedKeywords.tiktokFriends))
    }

    @Test
    fun unrelatedOrPartialWordsAreNotRecognized() {
        fun matches(nodeText: String, keywords: List<String>) =
            keywords.any { nodeText.contains(it, ignoreCase = true) }

        assertFalse(matches("Following", FeedKeywords.tiktokRecommendations))
        assertFalse(matches("Recommended", FeedKeywords.tiktokRecommendations))
        assertFalse(matches("Подписки", FeedKeywords.tiktokFriends))
    }
}
