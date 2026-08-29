package com.example.socialblock

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

/**
 * Watches which app is in the foreground.
 *
 * - If the foreground app is one of our tracked/limited apps, we start a 1-second
 *   ticking timer that adds to that app's usage counter.
 * - Every time the foreground app changes (or once a second while it stays the same),
 *   we check whether that app is now over its daily limit. If so, we immediately
 *   launch BlockActivity, which takes over the screen and sends the user home -
 *   effectively stopping the app from being used even though it was tapped open.
 */
class BlockAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var currentPackage: String? = null
    private var tickingRunnable: Runnable? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (pkg == packageName) return // ignore our own app/block screen

        if (pkg != currentPackage) {
            currentPackage = pkg
            restartTicking(pkg)
        }

        // Check immediately on every window change (covers the instant the app opens)
        checkAndBlockIfNeeded(pkg)
    }

    private fun restartTicking(pkg: String) {
        tickingRunnable?.let { handler.removeCallbacks(it) }

        val limits = PrefsManager.getLimits(applicationContext)
        val isTracked = limits.any { it.packageName == pkg }
        if (!isTracked) return

        tickingRunnable = object : Runnable {
            override fun run() {
                if (currentPackage != pkg) return // app changed, stop this loop
                PrefsManager.addUsageSeconds(applicationContext, pkg, 1)
                checkAndBlockIfNeeded(pkg)
                handler.postDelayed(this, 1000L)
            }
        }
        handler.postDelayed(tickingRunnable!!, 1000L)
    }

    private fun checkAndBlockIfNeeded(pkg: String) {
        if (PrefsManager.isOverLimit(applicationContext, pkg)) {
            val limit = PrefsManager.getLimits(applicationContext).find { it.packageName == pkg }
            val intent = Intent(this, BlockActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(BlockActivity.EXTRA_APP_NAME, limit?.appName ?: pkg)
            }
            startActivity(intent)
        }
    }

    override fun onInterrupt() {
        tickingRunnable?.let { handler.removeCallbacks(it) }
    }
}
