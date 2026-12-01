package com.example.service

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.SystemActivityMonitor

class AetherNotificationListenerService : NotificationListenerService() {

    private var sessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        SystemActivityMonitor.attachListenerService(this)
        val cn = ComponentName(this, AetherNotificationListenerService::class.java)
        runCatching {
            SystemActivityMonitor.updateFromNotifications(this, activeNotifications)
        }
        SystemActivityMonitor.updateMediaSessions(this, cn)
        SystemActivityMonitor.pollDeviceAudioAndCallState(this)

        runCatching {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val listener = MediaSessionManager.OnActiveSessionsChangedListener { _: List<MediaController>? ->
                SystemActivityMonitor.updateMediaSessions(this, cn)
                SystemActivityMonitor.pollDeviceAudioAndCallState(this)
            }
            sessionsListener = listener
            msm?.addOnActiveSessionsChangedListener(listener, cn)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        SystemActivityMonitor.attachListenerService(null)
        sessionsListener?.let { listener ->
            runCatching {
                val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                msm?.removeOnActiveSessionsChangedListener(listener)
            }
        }
        sessionsListener = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        runCatching {
            SystemActivityMonitor.updateFromNotifications(this, activeNotifications)
        }
        SystemActivityMonitor.updateMediaSessions(
            this,
            ComponentName(this, AetherNotificationListenerService::class.java)
        )
        SystemActivityMonitor.pollDeviceAudioAndCallState(this)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        runCatching {
            SystemActivityMonitor.updateFromNotifications(this, activeNotifications)
        }
        SystemActivityMonitor.updateMediaSessions(
            this,
            ComponentName(this, AetherNotificationListenerService::class.java)
        )
        SystemActivityMonitor.pollDeviceAudioAndCallState(this)
    }
}
