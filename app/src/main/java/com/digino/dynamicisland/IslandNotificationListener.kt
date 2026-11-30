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

        val category = n.category ?: ""

        val media = category == Notification.CATEGORY_TRANSPORT
        val call = category == Notification.CATEGORY_CALL

        val packageName = sbn.packageName.lowercase()
        val content = "$title $text".lowercase()

        // Ignore VPN and permanent system notifications.
        if (packageName.contains("vpn") ||
            content.contains("vpn") ||
            category == Notification.CATEGORY_SERVICE ||
            category == Notification.CATEGORY_SYSTEM
        ) {
            return
        }

        // Ignore ongoing notifications except media and calls.
        if ((n.flags and Notification.FLAG_ONGOING_EVENT) != 0 &&
            !media && !call
        ) {
            return
        }

        if (title.isBlank() && text.isBlank()) return

        val intent = Intent("com.digino.dynamicisland.EVENT").apply {
            setPackage(this@IslandNotificationListener.packageName)
            putExtra("title", title)
            putExtra("text", text)
            putExtra("media", media)
            putExtra("call", call)
        }

        sendBroadcast(intent)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.notification.category == Notification.CATEGORY_TRANSPORT) {
            val intent = Intent("com.digino.dynamicisland.CLEAR").apply {
                setPackage(this@IslandNotificationListener.packageName)
            }

            sendBroadcast(intent)
        }
    }
}
