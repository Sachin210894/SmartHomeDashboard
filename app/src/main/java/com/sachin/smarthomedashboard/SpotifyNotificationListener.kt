package com.sachin.smarthomedashboard

import android.service.notification.NotificationListenerService

/**
 * Declares the user-authorised notification listener endpoint required by
 * Android MediaSessionManager to expose active Spotify media controls.
 * The dashboard reads media metadata through the active media session.
 */
class SpotifyNotificationListener : NotificationListenerService()
