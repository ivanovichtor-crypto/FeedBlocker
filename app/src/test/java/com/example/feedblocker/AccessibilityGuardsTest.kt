package com.example.feedblocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityGuardsTest {

    private class Node(val name: String, val clickable: Boolean, val clickResult: Boolean) {
        var parent: Node? = null
        var clickAttempts = 0
        fun performClick(): Boolean {
            clickAttempts++
            return clickResult
        }
    }

    private fun click(start: Node, recycled: MutableList<String>): Boolean =
        clickFirstClickable(
            start = start,
            isClickable = { it.clickable },
            performClick = { it.performClick() },
            parentOf = { it.parent },
            recycle = { recycled += it.name },
        )

    @Test
    fun successfulClickOnTheNodeItselfIsReported() {
        val recycled = mutableListOf<String>()
        val node = Node("friends", clickable = true, clickResult = true)
        assertTrue(click(node, recycled))
        assertEquals(1, node.clickAttempts)
        assertEquals(emptyList<String>(), recycled)
    }

    @Test
    fun refusedClickIsNotSuccessAndClickableParentIsTried() {
        val recycled = mutableListOf<String>()
        val tab = Node("friends", clickable = true, clickResult = false)
        val row = Node("row", clickable = true, clickResult = false)
        val container = Node("container", clickable = true, clickResult = true)
        tab.parent = row
        row.parent = container

        assertTrue(click(tab, recycled))
        assertEquals(1, tab.clickAttempts)
        assertEquals(1, row.clickAttempts)
        assertEquals(1, container.clickAttempts)
        // Only nodes obtained via parent are recycled; the caller owns the starting node.
        assertEquals(listOf("row", "container"), recycled)
    }

    @Test
    fun allRefusedClicksReturnFalseAndRecycleOnlySearchOwnedParents() {
        val recycled = mutableListOf<String>()
        val tab = Node("friends", clickable = true, clickResult = false)
        val row = Node("row", clickable = false, clickResult = true)
        val root = Node("root", clickable = true, clickResult = false)
        tab.parent = row
        row.parent = root

        assertFalse(click(tab, recycled))
        assertEquals(1, tab.clickAttempts)
        assertEquals(0, row.clickAttempts) // not clickable, so no attempt
        assertEquals(1, root.clickAttempts)
        assertEquals(listOf("row", "root"), recycled)
    }

    @Test
    fun nonClickableLeafWalksUpWithoutClickingIt() {
        val recycled = mutableListOf<String>()
        val label = Node("Friends label", clickable = false, clickResult = true)
        val button = Node("button", clickable = true, clickResult = true)
        label.parent = button

        assertTrue(click(label, recycled))
        assertEquals(0, label.clickAttempts)
        assertEquals(1, button.clickAttempts)
        assertEquals(listOf("button"), recycled)
    }

    @Test
    fun nodeWithoutClickableAncestorFails() {
        val recycled = mutableListOf<String>()
        val label = Node("label", clickable = false, clickResult = false)
        assertFalse(click(label, recycled))
        assertEquals(0, label.clickAttempts)
        assertTrue(recycled.isEmpty())
    }

    @Test
    fun rootMustBelongToTheEventPackage() {
        val tiktok = "com.zhiliaoapp.musically"
        val youtube = "com.google.android.youtube"
        assertTrue(FeedBlockerAccessibilityService.rootMatchesEvent(tiktok, tiktok))
        assertTrue(FeedBlockerAccessibilityService.rootMatchesEvent(youtube, youtube))
        assertFalse(FeedBlockerAccessibilityService.rootMatchesEvent(youtube, tiktok))
        assertFalse(FeedBlockerAccessibilityService.rootMatchesEvent("com.example.feedblocker", tiktok))
        assertFalse(FeedBlockerAccessibilityService.rootMatchesEvent(null, tiktok))
        assertFalse(FeedBlockerAccessibilityService.rootMatchesEvent("", tiktok))
        // No prefix matching: a look-alike package is another app.
        assertFalse(FeedBlockerAccessibilityService.rootMatchesEvent("$tiktok.other", tiktok))
        assertFalse(FeedBlockerAccessibilityService.rootMatchesEvent(tiktok, "$tiktok.other"))
    }
}
