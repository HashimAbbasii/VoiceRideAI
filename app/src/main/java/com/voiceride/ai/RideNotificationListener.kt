package com.voiceride.ai

import android.app.Notification
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Speaks when a ride app sends a new notification, and records its contents while the test
 * switch is on. Never opens, dismisses or answers a notification.
 */
class RideNotificationListener : NotificationListenerService() {

    // One per app, so an alert from one never silences the other.
    private val filters = HashMap<String, AlertFilter>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!CaptureStore.isTarget(this, sbn.packageName)) return
        if (isOwnStatus(sbn)) return
        alert(sbn)
        if (CaptureStore.isEnabled(this)) record(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        filters[sbn.packageName]?.removed(sbn.key)
    }

    private fun isOwnStatus(sbn: StatusBarNotification) =
        sbn.packageName == packageName && sbn.notification.channelId == AssistantService.CHANNEL

    // The wording does not claim "new ride": we have not yet seen what these apps send.
    private fun alert(sbn: StatusBarNotification) {
        val notification = sbn.notification
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = notification.extras
        val content = "${extras.getCharSequence(Notification.EXTRA_TITLE)}" +
            "${extras.getCharSequence(Notification.EXTRA_TEXT)}"
        val urgent = notification.fullScreenIntent != null ||
            notification.category == Notification.CATEGORY_CALL
        val filter = filters.getOrPut(sbn.packageName) { AlertFilter() }
        if (filter.shouldAlert(sbn.key, content, sbn.isOngoing, urgent, SystemClock.elapsedRealtime())) {
            val app = RideApp.of(sbn.packageName)
            // With the ride app in front its screen is read, and during a trip all is quiet.
            if (app == null || !(DriveState.onTrip || DriveState.isRideAppInFront())) {
                Announcer.alert(this, app?.alert ?: R.string.test_alert)
            }
        }
    }

    private fun record(sbn: StatusBarNotification) {
        val notification = sbn.notification
        val extras = notification.extras
        val body = buildString {
            appendLine(
                "category=${notification.category} channel=${notification.channelId} " +
                    "ongoing=${sbn.isOngoing} fullScreen=${notification.fullScreenIntent != null}"
            )
            // Chat messages are private and are not ride details.
            if (notification.category == Notification.CATEGORY_MESSAGE ||
                extras.containsKey(Notification.EXTRA_MESSAGES)
            ) {
                appendLine("message notification, text not saved")
                return@buildString
            }
            listOf(
                Notification.EXTRA_TITLE,
                Notification.EXTRA_TEXT,
                Notification.EXTRA_BIG_TEXT,
                Notification.EXTRA_SUB_TEXT,
                Notification.EXTRA_INFO_TEXT,
            ).forEach { key ->
                val value = Redactor.clean(extras.getCharSequence(key))
                if (value.isNotEmpty()) appendLine("$key=$value")
            }
            notification.actions?.forEach { appendLine("action=${Redactor.clean(it.title)}") }
        }
        CaptureStore.add(this, "NOTIFICATION", sbn.packageName, body)
    }
}
