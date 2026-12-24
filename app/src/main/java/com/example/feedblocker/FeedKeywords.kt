package com.example.feedblocker

/**
 * Text labels of the TikTok UI that identify the recommendation feed and the Friends tab.
 * "Рекомендации"/"Друзья" are Russian, "For You"/"Friends" are the English UI labels.
 * findAccessibilityNodeInfosByText matches text case-insensitively.
 */
internal object FeedKeywords {
    val tiktokRecommendations = listOf("Рекомендации", "For You")
    val tiktokFriends = listOf("Друзья", "Friends")
}
