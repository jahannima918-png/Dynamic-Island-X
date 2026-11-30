package com.digino.dynamicisland

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.content.*
import android.app.Notification
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.content.ComponentName

class IslandNotificationListener : NotificationListenerService() {

    private var mediaManager: MediaSessionManager? = null
    private var currentController: MediaController? = null

    private val sessionListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateMediaController(controllers)
        }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishMedia()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishMedia()
        }

        override fun onSessionDestroyed() {
            clearMedia()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()

        try {
            mediaManager =
                getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager

            mediaManager?.addOnActiveSessionsChangedListener(
                sessionListener,
                ComponentName(this, IslandNotificationListener::class.java)
            )

            updateMediaController(mediaManager?.getActiveSessions(
                ComponentName(this, IslandNotificationListener::class.java)
            ))
        } catch (_: Exception) {}
    }

    private fun updateMediaController(controllers: List<MediaController>?) {
        currentController?.unregisterCallback(mediaCallback)
        currentController = controllers?.firstOrNull()

        currentController?.registerCallback(mediaCallback)
        publishMedia()
    }

    private fun publishMedia() {
        val controller = currentController ?: return
        val state = controller.playbackState?.state

        if (state != PlaybackState.STATE_PLAYING) {
            clearMedia()
            return
        }

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""

        if (title.isBlank()) return

        sendIslandEvent(
            title,
            artist,
            media = true,
            call = false
        )
    }

    private fun clearMedia() {
        val intent = Intent("com.digino.dynamicisland.CLEAR").apply {
            setPackage(packageName)
        }
        sendBroadcast(intent)
    }

    private fun sendIslandEvent(
        title: String,
        text: String,
        media: Boolean,
        call: Boolean
    ) {
        val intent = Intent("com.digino.dynamicisland.EVENT").apply {
            setPackage(packageName)
            putExtra("title", title)
            putExtra("text", text)
            putExtra("media", media)
            putExtra("call", call)
        }
        sendBroadcast(intent)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification
        val extras = n.extras ?: return
        val category = n.category ?: ""

        // Media is handled by MediaSession.
        if (category == Notification.CATEGORY_TRANSPORT) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        val packageNameLower = sbn.packageName.lowercase()
        val content = "$title $text".lowercase()

        if (packageNameLower.contains("vpn") ||
            content.contains("vpn") ||
            category == Notification.CATEGORY_SERVICE ||
            category == Notification.CATEGORY_SYSTEM
        ) return

        val call = category == Notification.CATEGORY_CALL

        if ((n.flags and Notification.FLAG_ONGOING_EVENT) != 0 && !call) return
        if (title.isBlank() && text.isBlank()) return

        sendIslandEvent(title, text, false, call)
    }

    override fun onDestroy() {
        try {
            currentController?.unregisterCallback(mediaCallback)
            mediaManager?.removeOnActiveSessionsChangedListener(sessionListener)
        } catch (_: Exception) {}

        super.onDestroy()
    }
}
