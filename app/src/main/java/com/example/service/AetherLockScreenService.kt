package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import com.example.LockScreenActivity
import com.example.MainActivity
import com.example.R

class AetherLockScreenService : Service() {

    companion object {
        const val ACTION_START = "com.example.aether.ACTION_START_LOCK_SERVICE"
        const val ACTION_STOP = "com.example.aether.ACTION_STOP_LOCK_SERVICE"
        private const val CHANNEL_ID = "aether_default_lock_screen"
        private const val NOTIFICATION_ID = 2610
        private const val LAUNCH_COOLDOWN_MS = 1200L
        private const val SCREEN_OFF_DELAY_MS = 240L

        @Volatile
        private var lastLaunchAttemptMs: Long = 0L

        fun sync(context: Context, enabled: Boolean) {
            val canDraw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else true
            if (enabled && canDraw) {
                val intent = Intent(context, AetherLockScreenService::class.java).apply {
                    action = ACTION_START
                }
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                }
            } else {
                val intent = Intent(context, AetherLockScreenService::class.java).apply {
                    action = ACTION_STOP
                }
                runCatching { context.stopService(intent) }
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingOffLaunch = Runnable {
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        val stillScreenOff = pm != null && !pm.isInteractive
        val now = SystemClock.elapsedRealtime()
        if (stillScreenOff && !LockScreenActivity.isShowing &&
            now - LockScreenActivity.lastUnlockedAtMs > LAUNCH_COOLDOWN_MS
        ) {
            launchLockScreenActivity()
        }
    }
    private var screenReceiver: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        registerScreenStateReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        registerScreenStateReceiver()
        return START_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        unregisterScreenStateReceiver()
        super.onDestroy()
    }

    private fun registerScreenStateReceiver() {
        if (screenReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val pm = getSystemService(POWER_SERVICE) as? PowerManager
                val now = SystemClock.elapsedRealtime()
                when (action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        mainHandler.removeCallbacks(pendingOffLaunch)
                        if (!LockScreenActivity.isShowing &&
                            now - LockScreenActivity.lastUnlockedAtMs > LAUNCH_COOLDOWN_MS
                        ) {
                            mainHandler.postDelayed(pendingOffLaunch, SCREEN_OFF_DELAY_MS)
                        }
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        mainHandler.removeCallbacks(pendingOffLaunch)
                        val interactive = pm?.isInteractive ?: true
                        if (interactive && !LockScreenActivity.isShowing &&
                            now - LockScreenActivity.lastUnlockedAtMs > LAUNCH_COOLDOWN_MS
                        ) {
                            launchLockScreenActivity()
                        }
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        mainHandler.removeCallbacks(pendingOffLaunch)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
        screenReceiver = receiver
    }

    private fun unregisterScreenStateReceiver() {
        val receiver = screenReceiver ?: return
        runCatching { unregisterReceiver(receiver) }
        screenReceiver = null
    }

    private fun launchLockScreenActivity() {
        val now = SystemClock.elapsedRealtime()
        if (LockScreenActivity.isShowing) return
        if (now - LockScreenActivity.lastUnlockedAtMs < LAUNCH_COOLDOWN_MS) return
        if (now - lastLaunchAttemptMs < LAUNCH_COOLDOWN_MS) return
        lastLaunchAttemptMs = now
        val intent = Intent(this, LockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        runCatching { startActivity(intent) }
    }

    private fun startAsForeground() {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 1, launchIntent, piFlags)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Aether Default Lock Screen",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                setShowBadge(false)
            }
            nm?.createNotificationChannel(channel)
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notification = builder
            .setContentTitle("Aether Lock Screen")
            .setContentText("iOS 26 Dynamic Lock Screen active")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }
}
