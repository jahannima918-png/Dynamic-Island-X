package com.digino.dynamicisland

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.content.Intent
import android.app.Notification

class IslandNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification
        val extras = n.extras ?: return

        val title = extras.getCharSequence(
            Notification.EXTRA_TITLE
        )?.toString() ?: ""

        val text = extras.getCharSequence(
            Notification.EXTRA_BIG_TEXT
        )?.toString()
            ?: extras.getCharSequence(
                Notification.EXTRA_TEXT
            )?.toString() ?: ""

        if (title.isBlank() && text.isBlank()) return

        val media = n.category == Notification.CATEGORY_TRANSPORT

        val intent = Intent("com.digino.dynamicisland.EVENT").apply {
            setPackage(packageName)
            putExtra("title", title)
            putExtra("text", text)
            putExtra("package", sbn.packageName)
            putExtra("media", media)
        }

        sendBroadcast(intent)
    }
}
