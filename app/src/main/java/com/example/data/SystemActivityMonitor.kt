package com.example.data

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.view.KeyEvent
import com.example.model.LiveSystemActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.lang.ref.WeakReference

object SystemActivityMonitor {

    private val _activity = MutableStateFlow(LiveSystemActivity())
    val activity: StateFlow<LiveSystemActivity> = _activity.asStateFlow()

    @Volatile
    private var activeMediaControllerRef: WeakReference<MediaController>? = null

    @Volatile
    private var callStartRealtimeMs: Long = 0L

    @Volatile
    private var lastNotificationCallTitle: String = ""

    @Volatile
    private var lastNotificationCallActive: Boolean = false

    @Volatile
    private var lastSessionTitle: String = ""

    @Volatile
    private var lastSessionArtist: String = ""

    @Volatile
    private var lastSessionPlaying: Boolean = false

    @Volatile
    private var lastSessionPackage: String? = null

    @Volatile
    private var lastNotificationCounts: Map<String, Int> = emptyMap()

    fun hasNotificationAccess(context: Context): Boolean {
        return runCatching {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: ""
            flat.split(":").any { component ->
                val cn = ComponentName.unflattenFromString(component)
                cn?.packageName == context.packageName
            }
        }.getOrDefault(false)
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun buildNotificationAccessIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildOverlayPermissionIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

    fun updateFromNotifications(sbns: Array<StatusBarNotification>?) {
        val callNotification = sbns?.firstOrNull { sbn ->
            val n = sbn.notification
            n.category == Notification.CATEGORY_CALL
        }
        if (callNotification != null) {
            val extras = callNotification.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            lastNotificationCallActive = true
            lastNotificationCallTitle = when {
                title.isNotEmpty() -> title
                text.isNotEmpty() -> text
                else -> "Active Call"
            }
            if (callStartRealtimeMs == 0L) {
                callStartRealtimeMs = callNotification.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            }
        } else {
            lastNotificationCallActive = false
            lastNotificationCallTitle = ""
        }

        val counts = mutableMapOf<String, Int>()
        sbns?.forEach { sbn ->
            val pkg = sbn.packageName
            if (pkg.isNullOrBlank() || pkg == "com.example") return@forEach
            val n = sbn.notification ?: return@forEach
            if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return@forEach
            if (n.category == Notification.CATEGORY_TRANSPORT) return@forEach
            val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0
            val countOngoing = n.category in setOf(
                Notification.CATEGORY_CALL,
                Notification.CATEGORY_MESSAGE,
                Notification.CATEGORY_EMAIL,
                Notification.CATEGORY_SOCIAL
            )
            if (isOngoing && !countOngoing) return@forEach
            val increment = n.number.coerceAtLeast(1)
            counts[pkg] = (counts[pkg] ?: 0) + increment
        }
        lastNotificationCounts = counts.toMap()
    }

    fun updateMediaSessions(context: Context, listenerComponent: ComponentName) {
        runCatching {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val controllers = msm.getActiveSessions(listenerComponent)
            val playingController = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_BUFFERING ||
                    it.playbackState?.state == PlaybackState.STATE_PAUSED
            } ?: controllers.firstOrNull()

            activeMediaControllerRef = playingController?.let { WeakReference(it) }
            if (playingController != null) {
                val meta = playingController.metadata
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    ?: ""
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)
                    ?: ""
                val state = playingController.playbackState?.state
                lastSessionTitle = title.trim()
                lastSessionArtist = artist.trim()
                lastSessionPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
                lastSessionPackage = playingController.packageName
            } else {
                lastSessionTitle = ""
                lastSessionArtist = ""
                lastSessionPlaying = false
                lastSessionPackage = null
            }
        }
    }

    fun pollDeviceAudioAndCallState(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val audioMode = am?.mode ?: AudioManager.MODE_NORMAL
        val isAudioCall = audioMode == AudioManager.MODE_IN_CALL ||
            audioMode == AudioManager.MODE_IN_COMMUNICATION ||
            audioMode == AudioManager.MODE_RINGTONE

        var activeCall = lastNotificationCallActive || isAudioCall
        var activeMusicPlayback = am?.isMusicActive == true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && am != null) {
            runCatching {
                val configs: List<AudioPlaybackConfiguration> = am.activePlaybackConfigurations
                for (cfg in configs) {
                    val usage = cfg.audioAttributes.usage
                    if (usage == android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION ||
                        usage == android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING
                    ) {
                        activeCall = true
                    }
                    if (usage == android.media.AudioAttributes.USAGE_MEDIA ||
                        usage == android.media.AudioAttributes.USAGE_GAME
                    ) {
                        activeMusicPlayback = true
                    }
                }
            }
        }

        if (activeCall) {
            if (callStartRealtimeMs == 0L) {
                callStartRealtimeMs = System.currentTimeMillis()
            }
        } else {
            callStartRealtimeMs = 0L
        }

        val notifGranted = hasNotificationAccess(context)
        val overlayGranted = hasOverlayPermission(context)

        val resolvedCallLabel = when {
            !activeCall -> ""
            lastNotificationCallTitle.isNotBlank() -> lastNotificationCallTitle
            audioMode == AudioManager.MODE_RINGTONE -> "Incoming Call"
            else -> "Active Call"
        }

        val effectivePlaying = lastSessionPlaying || activeMusicPlayback
        val hasSession = activeMediaControllerRef?.get() != null || effectivePlaying

        val resolvedTitle = when {
            lastSessionTitle.isNotBlank() -> lastSessionTitle
            effectivePlaying -> "Now Playing"
            else -> ""
        }
        val resolvedArtist = when {
            lastSessionArtist.isNotBlank() -> lastSessionArtist
            effectivePlaying && notifGranted -> "Media Audio"
            effectivePlaying -> "System Audio Active"
            else -> ""
        }

        _activity.update {
            LiveSystemActivity(
                isCallActive = activeCall,
                callLabel = resolvedCallLabel,
                callStartedAtMs = callStartRealtimeMs,
                isMusicPlaying = effectivePlaying,
                hasActiveMediaSession = hasSession,
                musicTitle = resolvedTitle,
                musicArtist = resolvedArtist,
                musicSourcePackage = lastSessionPackage,
                hasNotificationAccess = notifGranted,
                hasOverlayPermission = overlayGranted,
                notificationCounts = lastNotificationCounts
            )
        }
    }

    fun playPause(context: Context): Boolean {
        val controller = activeMediaControllerRef?.get()
        if (controller != null) {
            val state = controller.playbackState?.state
            return runCatching {
                if (state == PlaybackState.STATE_PLAYING) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
                true
            }.getOrDefault(false)
        }
        return sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun skipNext(context: Context): Boolean {
        val controller = activeMediaControllerRef?.get()
        if (controller != null) {
            return runCatching {
                controller.transportControls.skipToNext()
                true
            }.getOrDefault(false)
        }
        return sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun skipPrevious(context: Context): Boolean {
        val controller = activeMediaControllerRef?.get()
        if (controller != null) {
            return runCatching {
                controller.transportControls.skipToPrevious()
                true
            }.getOrDefault(false)
        }
        return sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    private fun sendMediaKey(context: Context, keyCode: Int): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            true
        }.getOrDefault(false)
    }
}
