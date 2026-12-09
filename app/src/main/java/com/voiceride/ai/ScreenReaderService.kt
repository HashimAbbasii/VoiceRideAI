package com.voiceride.ai

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * Reads out the rides in front of the driver, keeps quiet during a trip, and records the text on
 * ride app screens while the test switch is on. A floating button switches the speaker.
 * Read only: this service never performs an action, and its configuration does not ask for
 * the ability to make gestures.
 */
class ScreenReaderService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val scanTask = Runnable { scan() }
    private var pending = false
    private var last = ""
    private val rides = RideQueue()
    private val trip = TripWatch()
    private var button: SpeakerButton? = null
    private val watchButton = Runnable { hideButtonIfLeft() }

    override fun onServiceConnected() {
        button = SpeakerButton(this, onTap = ::pressed, onHold = ::readNow)
        DriveState.isRideAppInFront = { RideApp.of(rootInActiveWindow?.packageName) != null }
        accessibilityButtonController.registerAccessibilityButtonCallback(
            object : AccessibilityButtonController.AccessibilityButtonCallback() {
                override fun onClicked(controller: AccessibilityButtonController) = pressed()
            },
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED && RideApp.of(event.packageName) != null) {
            tapped(event)
        } else {
            scheduleScan()
        }
    }

    // Whatever was being read is now behind the driver, so stop and read what comes up.
    private fun tapped(event: AccessibilityEvent) {
        Announcer.stop()
        rides.restart()
        val now = SystemClock.elapsedRealtime()
        (event.text + event.contentDescription).forEach { label ->
            if (label != null) trip.tapped(label.toString(), now)
        }
        // Give the next screen time to appear.
        handler.removeCallbacks(scanTask)
        pending = true
        handler.postDelayed(scanTask, AFTER_TAP_MS)
    }

    private fun scheduleScan() {
        if (pending) return
        // Screens change many times a second, so look at most once per interval.
        pending = true
        handler.postDelayed(scanTask, INTERVAL_MS)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        button?.detach()
        button = null
        DriveState.isRideAppInFront = { false }
        DriveState.onTrip = false
        super.onDestroy()
    }

    // All windows, because a ride offer may be drawn as a pop-up over another app.
    // The speaker button's own window is left out.
    private fun roots(): List<AccessibilityNodeInfo> =
        windows.filter { it.type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY }
            .mapNotNull { it.root }
            .ifEmpty { listOfNotNull(rootInActiveWindow) }

    private fun rideScreens(roots: List<AccessibilityNodeInfo>): List<ScreenNode> =
        roots.filter { RideApp.of(it.packageName) != null }.mapNotNull { tree(it) }

    private fun scan() {
        pending = false
        val roots = roots()
        val screens = rideScreens(roots)
        val onScreen = screens.flatMap(RideScreen::rides)
        val now = SystemClock.elapsedRealtime()

        val wasOnTrip = trip.onTrip
        if (screens.isNotEmpty()) trip.update(screens.flatMap { it.text() }, onScreen.size, now)
        DriveState.onTrip = trip.onTrip
        if (screens.isNotEmpty()) showButton()

        if (trip.onTrip) {
            if (!wasOnTrip) {
                Announcer.stop()
                rides.restart()
            }
        } else if (!Speaker.isOff(this)) {
            if (rides.update(onScreen, now)) Announcer.stop()
            if (!Announcer.isBusy) {
                rides.next(onScreen, now)?.let {
                    Announcer.ride(this, Spoken.lines(this, R.string.ride_intro, it))
                }
            }
        }
        // While speaking, keep looking: the screen may change without sending anything.
        if (Announcer.isBusy || trip.isSettling) scheduleScan()
        if (CaptureStore.isEnabled(this)) record(roots)
    }

    // Switches the speaker off, or back on. During a trip it ends the quiet instead.
    private fun pressed() {
        val turnOn = Speaker.isOff(this) || trip.onTrip
        Speaker.setOff(this, !turnOn)
        if (turnOn) {
            trip.end()
            DriveState.onTrip = false
        }
        Announcer.stop()
        Announcer.confirm(this, if (turnOn) R.string.speaker_on else R.string.speaker_off)
        rides.restart()
        updateButton()
        scheduleScan()
    }

    private fun showButton() {
        val current = button ?: return
        updateButton()
        current.attach()
        handler.removeCallbacks(watchButton)
        handler.postDelayed(watchButton, WATCH_MS)
    }

    private fun updateButton() {
        button?.show(
            when {
                Speaker.isOff(this) -> SpeakerButton.State.OFF
                trip.onTrip -> SpeakerButton.State.TRIP
                else -> SpeakerButton.State.ON
            },
        )
    }

    // Leaving a ride app sends no events, so check while the button is up.
    private fun hideButtonIfLeft() {
        if (roots().any { RideApp.of(it.packageName) != null }) {
            handler.postDelayed(watchButton, WATCH_MS)
        } else {
            button?.detach()
        }
    }

    // Holding the button reads the whole screen, for a ride that was not recognised.
    private fun readNow() {
        if (Speaker.isOff(this)) return
        val screens = rideScreens(roots())
        if (screens.isEmpty()) {
            Announcer.say(this, R.string.open_ride_app)
            return
        }
        val text = RideScreen.all(screens.flatMap { it.text() })
        if (text.isEmpty()) {
            Announcer.say(this, R.string.screen_empty)
        } else {
            Announcer.say(this, Spoken.lines(this, R.string.screen_intro, text))
        }
    }

    /** The visible text, without anything typed by hand or looking personal. */
    private fun tree(
        node: AccessibilityNodeInfo,
        depth: Int = 0,
        visited: IntArray = intArrayOf(0),
    ): ScreenNode? {
        if (depth > MAX_DEPTH || ++visited[0] > MAX_NODES) return null
        val lines = mutableListOf<String>()
        if (node.isVisibleToUser && !node.isPassword && !node.isEditable) {
            val id = node.viewIdResourceName?.substringAfter('/')
            val raw = node.text?.takeIf { it.isNotBlank() } ?: node.contentDescription
            raw?.split('\n')?.forEach { part ->
                val line = Redactor.clean(part.trim(), id)
                if (line.isNotEmpty() && '<' !in line) lines.add(line)
            }
        }
        val children = (0 until node.childCount).mapNotNull { i ->
            node.getChild(i)?.let { tree(it, depth + 1, visited) }
        }
        val bounds = Rect().also(node::getBoundsInScreen)
        return ScreenNode(lines, bounds.top, bounds.left, children)
    }

    private fun visit(
        node: AccessibilityNodeInfo,
        depth: Int,
        visited: IntArray,
        action: (AccessibilityNodeInfo) -> Unit,
    ) {
        if (depth > MAX_DEPTH || ++visited[0] > MAX_NODES) return
        if (node.isVisibleToUser && !node.isPassword) action(node)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { visit(it, depth + 1, visited, action) }
        }
    }

    private fun record(roots: List<AccessibilityNodeInfo>) {
        for (root in roots) {
            val packageName = root.packageName ?: continue
            if (!CaptureStore.isTarget(this, packageName)) continue
            val body = StringBuilder()
            visit(root, 0, intArrayOf(0)) { describe(it, body) }
            val text = body.toString()
            if (text.isEmpty() || text == last) continue
            last = text
            CaptureStore.add(this, "SCREEN", packageName, text)
        }
    }

    private fun describe(node: AccessibilityNodeInfo, out: StringBuilder) {
        val id = node.viewIdResourceName?.substringAfter('/')
        // Anything typed by hand (chat, search) is not saved.
        val text = if (node.isEditable) "" else Redactor.clean(node.text, id)
        val description = Redactor.clean(node.contentDescription, id)
        if (text.isEmpty() && description.isEmpty() && !node.isClickable) return
        val bounds = Rect().also(node::getBoundsInScreen)
        out.append("id=").append(id ?: "-")
            .append(" type=").append(node.className?.toString()?.substringAfterLast('.'))
            .append(" clickable=").append(node.isClickable)
            .append(" at=").append(bounds.toShortString())
            .append(" text=").append(text)
            .append(" desc=").append(description)
            .append('\n')
    }

    private companion object {
        const val INTERVAL_MS = 700L
        const val AFTER_TAP_MS = 1_200L
        const val WATCH_MS = 1_500L
        const val MAX_DEPTH = 40
        const val MAX_NODES = 600
    }
}
