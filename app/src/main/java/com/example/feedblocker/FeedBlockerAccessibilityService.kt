package com.example.feedblocker

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class FeedBlockerAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "FeedBlocker"
        private const val TIKTOK_PACKAGE = "com.zhiliaoapp.musically"
        private const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val MIN_INTERVAL_MS = 800L
        private const val PAUSE_CACHE_MS = 1000L
        private const val SLOW_EVENT_MS = 16L

        /** A root is safe to inspect only when it belongs to the package of the current event. */
        internal fun rootMatchesEvent(rootPackage: String?, eventPackage: String): Boolean =
            rootPackage != null && rootPackage == eventPackage
    }

    private var isBlocking = false
    private var lastBlockTime = 0L
    private var pauseUntilCached = 0L
    private var lastPauseCheckElapsed = 0L

    // Один переиспользуемый Handler вместо создания нового объекта
    // на каждое заблокированное появление ленты TikTok.
    private val mainHandler = Handler(Looper.getMainLooper())
    private val resetBlockingFlag = Runnable { isBlocking = false }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || isBlocking) return

        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            type != AccessibilityEvent.TYPE_VIEW_SCROLLED
        ) {
            return
        }

        // Сначала — самые дешёвые проверки в памяти (пакет и троттлинг),
        // и только потом — чтение состояния паузы из SharedPreferences
        // (кешируется на 1 секунду в isPausedCached). Так каждое событие
        // скролла внутри уже отброшенного 800-мс окна вообще не трогает
        // SharedPreferences.
        val packageName = event.packageName?.toString() ?: return
        if (packageName != TIKTOK_PACKAGE && packageName != YOUTUBE_PACKAGE) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastBlockTime < MIN_INTERVAL_MS) return

        if (isPausedCached(now)) return

        val started = if (BuildConfig.DEBUG) now else 0L
        val root = rootInActiveWindow ?: return
        if (!rootMatchesEvent(root.packageName?.toString(), packageName)) {
            // The active window can belong to another app (e.g. an overlay or a transition).
            // Never inspect or act on a tree that does not belong to the event's package.
            recycleNode(root)
            return
        }
        try {
            when (packageName) {
                TIKTOK_PACKAGE -> handleTikTok(root)
                YOUTUBE_PACKAGE -> handleYouTube(root)
            }
        } finally {
            recycleNode(root)
            if (BuildConfig.DEBUG) {
                val dt = SystemClock.elapsedRealtime() - started
                if (dt > SLOW_EVENT_MS) {
                    Log.w(TAG, "slow a11y ${dt}ms type=$type pkg=$packageName")
                }
            }
        }
    }

    private fun isPausedCached(nowElapsed: Long): Boolean {
        if (nowElapsed - lastPauseCheckElapsed >= PAUSE_CACHE_MS) {
            lastPauseCheckElapsed = nowElapsed
            pauseUntilCached = PrefsHelper.getPauseUntil(this)
        }
        return System.currentTimeMillis() < pauseUntilCached
    }

    private fun handleTikTok(root: AccessibilityNodeInfo) {
        val recommendationsNodes = findTextNodes(root, FeedKeywords.tiktokRecommendations)
        val found = recommendationsNodes.isNotEmpty()
        recycleNodes(recommendationsNodes)
        if (!found) return

        Log.d(TAG, "Найдено 'Рекомендации' — переходим в Друзья")
        isBlocking = true
        lastBlockTime = SystemClock.elapsedRealtime()

        val success = switchToFriendsTab(root)
        if (!success) {
            Log.d(TAG, "Не удалось переключиться на Друзья")
            performGlobalAction(GLOBAL_ACTION_BACK)
        }

        mainHandler.removeCallbacks(resetBlockingFlag)
        mainHandler.postDelayed(resetBlockingFlag, MIN_INTERVAL_MS)
    }

    /** findAccessibilityNodeInfosByText is a case-insensitive containment search. */
    private fun findTextNodes(root: AccessibilityNodeInfo, keywords: List<String>): List<AccessibilityNodeInfo> =
        keywords.flatMap { root.findAccessibilityNodeInfosByText(it) }

    private fun switchToFriendsTab(root: AccessibilityNodeInfo): Boolean {
        val friendsTextNodes = findTextNodes(root, FeedKeywords.tiktokFriends)
        try {
            for (node in friendsTextNodes) {
                if (clickNodeOrClickableParent(node)) return true
            }
        } finally {
            recycleNodes(friendsTextNodes)
        }

        val navNodes = root.findAccessibilityNodeInfosByViewId("com.zhiliaoapp.musically:id/bottom_navigation")
        try {
            if (navNodes.isNotEmpty()) {
                val navContainer = navNodes[0]
                val friendsIndex = 1
                if (navContainer.childCount > friendsIndex) {
                    val friendsTab = navContainer.getChild(friendsIndex)
                    if (friendsTab != null) {
                        try {
                            if (clickNodeOrClickableParent(friendsTab)) return true
                        } finally {
                            recycleNode(friendsTab)
                        }
                    }
                }
            }
        } finally {
            recycleNodes(navNodes)
        }

        val friendsIdNodes = root.findAccessibilityNodeInfosByViewId("com.zhiliaoapp.musically:id/tab_friends")
        try {
            for (node in friendsIdNodes) {
                if (clickNodeOrClickableParent(node)) return true
            }
        } finally {
            recycleNodes(friendsIdNodes)
        }

        return false
    }

    /**
     * Tries the node itself, then each clickable ancestor, until ACTION_CLICK really returns
     * true. A clickable node can refuse the click; its result must not be reported as success,
     * so the search continues to a clickable parent. Nodes the search obtained via parent
     * are recycled before moving on or returning. The starting node is owned by the caller.
     */
    private fun clickNodeOrClickableParent(node: AccessibilityNodeInfo): Boolean =
        clickFirstClickable(
            start = node,
            isClickable = { it.isClickable },
            performClick = { it.performAction(AccessibilityNodeInfo.ACTION_CLICK) },
            parentOf = { it.parent },
            recycle = { recycleNode(it) },
        )

    private fun handleYouTube(root: AccessibilityNodeInfo) {
        val shortsNodes = root.findAccessibilityNodeInfosByViewId(
            "com.google.android.youtube:id/reel_player_page_container"
        )
        val found = shortsNodes.isNotEmpty()
        recycleNodes(shortsNodes)
        if (!found) return

        Log.d(TAG, "Обнаружены YouTube Shorts — назад")
        performGlobalAction(GLOBAL_ACTION_BACK)
        lastBlockTime = SystemClock.elapsedRealtime()
    }

    @Suppress("DEPRECATION")
    private fun recycleNode(node: AccessibilityNodeInfo) {
        try {
            node.recycle()
        } catch (_: Exception) {
        }
    }

    private fun recycleNodes(nodes: List<AccessibilityNodeInfo>) {
        for (node in nodes) {
            recycleNode(node)
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "Сервис прерван системой")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        lastPauseCheckElapsed = 0L
        // Re-enabling the service restores the status notification, including an active pause
        // and its pause-end alarm, from persisted state.
        NotificationSync.sync(this)
        Log.d(TAG, "Сервис запущен и подключён")
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        // Called by Android when the service is disabled/unbound. Do not rely on onDestroy()
        // for this: it is not guaranteed to run. Blocking itself stops with the service.
        NotificationHelper.dismissNotification(this)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacks(resetBlockingFlag)
        // Extra safety net for the disabled-service case; onUnbind is the primary signal.
        NotificationHelper.dismissNotification(this)
    }

}

/**
 * Shared by [FeedBlockerAccessibilityService.clickNodeOrClickableParent]; kept generic so the
 * click-result policy can be unit-tested without Android node objects.
 */
internal inline fun <T> clickFirstClickable(
    start: T,
    isClickable: (T) -> Boolean,
    performClick: (T) -> Boolean,
    parentOf: (T) -> T?,
    recycle: (T) -> Unit,
): Boolean {
    var current = start
    var ownedBySearch = false
    while (true) {
        if (isClickable(current) && performClick(current)) {
            if (ownedBySearch) recycle(current)
            return true
        }
        val parent = parentOf(current)
        if (parent == null) {
            // The starting node belongs to the caller; only search-owned nodes are recycled here.
            if (ownedBySearch) recycle(current)
            return false
        }
        if (ownedBySearch) recycle(current)
        current = parent
        ownedBySearch = true
    }
}
