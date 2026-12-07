package com.voiceride.ai

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Records the text on Yango's screens. Read only: this service never performs an action,
 * and its configuration does not ask for the ability to make gestures.
 */
class ScreenReaderService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var pending = false
    private var last = ""

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (pending || !CaptureStore.isEnabled(this)) return
        // Screens change many times a second, so take at most one snapshot per interval.
        pending = true
        handler.postDelayed(::snapshot, INTERVAL_MS)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun snapshot() {
        pending = false
        if (!CaptureStore.isEnabled(this)) return

        // All windows, because a ride offer may be drawn as a pop-up over another app.
        val roots = windows.mapNotNull { it.root }.ifEmpty { listOfNotNull(rootInActiveWindow) }
        for (root in roots) {
            val packageName = root.packageName ?: continue
            if (!CaptureStore.isTarget(this, packageName)) continue
            val body = StringBuilder()
            describe(root, 0, intArrayOf(0), body)
            val text = body.toString()
            if (text.isEmpty() || text == last) continue
            last = text
            CaptureStore.add(this, "SCREEN", packageName, text)
        }
    }

    private fun describe(node: AccessibilityNodeInfo, depth: Int, visited: IntArray, out: StringBuilder) {
        if (depth > MAX_DEPTH || ++visited[0] > MAX_NODES) return
        if (node.isVisibleToUser && !node.isPassword) {
            val id = node.viewIdResourceName?.substringAfter('/')
            // Anything typed by hand (chat, search) is not saved.
            val text = if (node.isEditable) "" else Redactor.clean(node.text, id)
            val description = Redactor.clean(node.contentDescription, id)
            if (text.isNotEmpty() || description.isNotEmpty() || node.isClickable) {
                val bounds = Rect().also(node::getBoundsInScreen)
                out.append("id=").append(id ?: "-")
                    .append(" type=").append(node.className?.toString()?.substringAfterLast('.'))
                    .append(" clickable=").append(node.isClickable)
                    .append(" at=").append(bounds.toShortString())
                    .append(" text=").append(text)
                    .append(" desc=").append(description)
                    .append('\n')
            }
        }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { describe(it, depth + 1, visited, out) }
        }
    }

    private companion object {
        const val INTERVAL_MS = 700L
        const val MAX_DEPTH = 40
        const val MAX_NODES = 600
    }
}
