package com.example.data

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.LiveSystemActivity
import com.example.model.LockScreenNotification
import com.example.service.AetherNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

object SystemActivityMonitor {

    private val _activity = MutableStateFlow(LiveSystemActivity())
    val activity: StateFlow<LiveSystemActivity> = _activity.asStateFlow()

    private val _albumArt = MutableStateFlow<ImageBitmap?>(null)
    val albumArt: StateFlow<ImageBitmap?> = _albumArt.asStateFlow()

    private val notificationIntents = ConcurrentHashMap<String, PendingIntent>()
    private val appLabelCache = ConcurrentHashMap<String, String>()

    @Volatile
    private var listenerServiceRef: WeakReference<AetherNotificationListenerService>? = null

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
    private var lastSessionDurationMs: Long = 0L

    @Volatile
    private var lastSessionPositionMs: Long = 0L

    @Volatile
    private var lastSessionUpdateTimeMs: Long = 0L

    @Volatile
    private var lastSessionPlaybackSpeed: Float = 1f

    @Volatile
    private var lastAlbumArtHash: Int = 0

    @Volatile
    private var lastNotificationCounts: Map<String, Int> = emptyMap()

    @Volatile
    private var lastNotifications: List<LockScreenNotification> = emptyList()

    fun attachListenerService(service: AetherNotificationListenerService?) {
        listenerServiceRef = service?.let { WeakReference(it) }
    }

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
        updateFromNotifications(listenerServiceRef?.get(), sbns)
    }

    fun updateFromNotifications(context: Context?, sbns: Array<StatusBarNotification>?) {
        val callNotification = sbns?.firstOrNull { sbn ->
            val n = sbn.notification
            n.category == Notification.CATEGORY_CALL
        }
        if (callNotification != null) {
            val extras = callNotification.notification.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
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
        val extracted = mutableListOf<LockScreenNotification>()
        val activeKeys = HashSet<String>()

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

            val extras = n.extras
            val appName = resolveAppLabel(context, pkg)
            val title = (extras?.getCharSequence(Notification.EXTRA_TITLE)
                ?: extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)
                ?: appName).toString().trim().ifEmpty { appName }
            val body = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)
                ?: "").toString().trim()

            if (title.isNotBlank() || body.isNotBlank()) {
                val itemKey = sbn.key ?: "$pkg:${sbn.id}:${sbn.postTime}"
                activeKeys.add(itemKey)
                n.contentIntent?.let { pi ->
                    notificationIntents[itemKey] = pi
                }
                extracted.add(
                    LockScreenNotification(
                        key = itemKey,
                        packageName = pkg,
                        appName = appName,
                        title = title,
                        text = body.ifEmpty { appName },
                        postTimeMs = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        category = n.category,
                        isOngoing = isOngoing,
                        isClearable = sbn.isClearable && !isOngoing,
                        groupCount = increment
                    )
                )
            }
        }

        notificationIntents.keys.retainAll(activeKeys)
        lastNotificationCounts = counts.toMap()
        lastNotifications = extracted.sortedByDescending { it.postTimeMs }.take(24)
    }

    private fun resolveAppLabel(context: Context?, packageName: String): String {
        appLabelCache[packageName]?.let { return it }
        if (context != null) {
            val resolved = runCatching {
                val pm = context.packageManager
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(packageName, 0)
                }
                pm.getApplicationLabel(appInfo).toString().trim()
            }.getOrNull()
            if (!resolved.isNullOrBlank()) {
                appLabelCache[packageName] = resolved
                return resolved
            }
        }
        return packageName.substringAfterLast('.')
            .replace('_', ' ')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    fun openNotification(context: Context, key: String, fallbackPackage: String): Boolean {
        val pending = notificationIntents[key]
        if (pending != null) {
            val launched = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = android.app.ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    pending.send(context, 0, null, null, null, null, opts.toBundle())
                } else {
                    pending.send()
                }
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(fallbackPackage)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return false
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun dismissNotification(key: String) {
        runCatching {
            listenerServiceRef?.get()?.cancelNotification(key)
        }
        notificationIntents.remove(key)
        val filtered = lastNotifications.filterNot { it.key == key }
        lastNotifications = filtered
        _activity.update { it.copy(notifications = filtered) }
    }

    fun clearAllClearableNotifications() {
        val service = listenerServiceRef?.get()
        val remaining = mutableListOf<LockScreenNotification>()
        lastNotifications.forEach { item ->
            if (item.isClearable) {
                runCatching { service?.cancelNotification(item.key) }
                notificationIntents.remove(item.key)
            } else {
                remaining.add(item)
            }
        }
        lastNotifications = remaining
        _activity.update { it.copy(notifications = remaining) }
    }

    fun updateMediaSessions(context: Context, listenerComponent: ComponentName) {
        runCatching {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val controllers = msm.getActiveSessions(listenerComponent)
            val playingController = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_BUFFERING
            } ?: controllers.firstOrNull { controller ->
                if (controller.playbackState?.state != PlaybackState.STATE_PAUSED) return@firstOrNull false
                val meta = controller.metadata
                val hasTitle = !(meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)).isNullOrBlank()
                val hasArtist = !(meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).isNullOrBlank()
                hasTitle || hasArtist
            }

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
                val playback = playingController.playbackState
                val state = playback?.state
                lastSessionTitle = title.trim()
                lastSessionArtist = artist.trim()
                lastSessionPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
                lastSessionPackage = playingController.packageName
                lastSessionDurationMs = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
                lastSessionPositionMs = (playback?.position ?: 0L).coerceAtLeast(0L)
                lastSessionUpdateTimeMs = playback?.lastPositionUpdateTime ?: 0L
                lastSessionPlaybackSpeed = playback?.playbackSpeed ?: 1f

                val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                if (rawArt != null && !rawArt.isRecycled) {
                    val sig = rawArt.width * 31 + rawArt.height + lastSessionTitle.hashCode()
                    if (sig != lastAlbumArtHash) {
                        lastAlbumArtHash = sig
                        val scaled = Bitmap.createScaledBitmap(rawArt, 144, 144, true)
                        _albumArt.value = scaled.asImageBitmap()
                    }
                } else {
                    lastAlbumArtHash = 0
                    _albumArt.value = null
                }
            } else {
                lastSessionTitle = ""
                lastSessionArtist = ""
                lastSessionPlaying = false
                lastSessionPackage = null
                lastSessionDurationMs = 0L
                lastSessionPositionMs = 0L
                lastSessionUpdateTimeMs = 0L
                lastAlbumArtHash = 0
                _albumArt.value = null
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

        val controller = activeMediaControllerRef?.get()
        val controllerState = controller?.playbackState?.state
        val isControllerActivelyPlaying = controllerState == PlaybackState.STATE_PLAYING ||
            controllerState == PlaybackState.STATE_BUFFERING
        val hasPausedMetadataSession = controllerState == PlaybackState.STATE_PAUSED &&
            (lastSessionTitle.isNotBlank() || lastSessionArtist.isNotBlank())

        // Only fall back to AudioManager.isMusicActive when Notification Access hasn't been granted yet,
        // because with Notification Access we inspect actual active MediaControllers.
        val audioMusicFallback = !notifGranted && (am?.isMusicActive == true)
        val effectivePlaying = isControllerActivelyPlaying || audioMusicFallback
        val hasSession = isControllerActivelyPlaying || hasPausedMetadataSession || audioMusicFallback

        val resolvedTitle = when {
            !hasSession -> ""
            lastSessionTitle.isNotBlank() -> lastSessionTitle
            effectivePlaying -> resolveAppLabel(context, lastSessionPackage ?: "Music").ifBlank { "Music Playing" }
            else -> ""
        }
        val resolvedArtist = when {
            !hasSession -> ""
            lastSessionArtist.isNotBlank() -> lastSessionArtist
            else -> ""
        }

        val computedPosition = if (isControllerActivelyPlaying && lastSessionUpdateTimeMs > 0L) {
            val delta = (SystemClock.elapsedRealtime() - lastSessionUpdateTimeMs).coerceAtLeast(0L)
            val advanced = lastSessionPositionMs + (delta * lastSessionPlaybackSpeed).toLong()
            if (lastSessionDurationMs > 0L) advanced.coerceAtMost(lastSessionDurationMs) else advanced
        } else {
            lastSessionPositionMs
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
                musicDurationMs = lastSessionDurationMs,
                musicPositionMs = computedPosition,
                hasNotificationAccess = notifGranted,
                hasOverlayPermission = overlayGranted,
                notificationCounts = lastNotificationCounts,
                notifications = lastNotifications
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
