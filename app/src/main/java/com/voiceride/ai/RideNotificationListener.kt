package com.voiceride.ai

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Records what Yango puts in its notifications. Never opens, dismisses or answers them. */
class RideNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!CaptureStore.isEnabled(this) || !CaptureStore.isTarget(this, sbn.packageName)) return

        val notification = sbn.notification
        val extras = notification.extras
        val body = buildString {
            appendLine("category=${notification.category} channel=${notification.channelId}")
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
