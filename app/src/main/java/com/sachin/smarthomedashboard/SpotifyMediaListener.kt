package com.sachin.smarthomedashboard

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class SpotifyMediaListener : NotificationListenerService() {
    companion object {
        const val ACTION_UPDATE = "com.sachin.smarthomedashboard.SPOTIFY_UPDATE"
        private const val SPOTIFY_PACKAGE = "com.spotify.music"
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn?.packageName != SPOTIFY_PACKAGE) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        if (title.isNotBlank()) publish(title, artist, true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn?.packageName == SPOTIFY_PACKAGE) publish("", "", false)
    }

    private fun publish(title: String, artist: String, active: Boolean) {
        val update = Intent(ACTION_UPDATE).apply {
            setPackage(packageName)
            putExtra("title", title)
            putExtra("artist", artist)
            putExtra("active", active)
        }
        sendBroadcast(update)
    }
}
