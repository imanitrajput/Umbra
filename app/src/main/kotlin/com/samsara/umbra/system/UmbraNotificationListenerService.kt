package com.samsara.umbra.system

import android.service.notification.NotificationListenerService

/**
 * Required system binding component so MediaBridge can observe active MediaSessions
 * (Spotify, YouTube Music, podcasts) strictly on-device when user grants access.
 */
class UmbraNotificationListenerService : NotificationListenerService()
