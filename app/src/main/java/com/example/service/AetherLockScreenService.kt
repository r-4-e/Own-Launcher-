package com.example.service

import android.app.ActivityOptions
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
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import com.example.LockScreenActivity
import com.example.MainActivity
import com.example.R

class AetherLockScreenService : Service() {

    companion object {
        const val ACTION_START = "com.example.aether.ACTION_START_LOCK_SERVICE"
        const val ACTION_STOP = "com.example.aether.ACTION_STOP_LOCK_SERVICE"
        private const val CHANNEL_ID = "aether_default_lock_screen"
        private const val NOTIFICATION_ID = 2610

        fun sync(context: Context, enabled: Boolean) {
            AetherLockCoordinator.isLockEnabled = enabled
            if (enabled) {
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
                AetherLockCoordinator.markUnlocked()
                val intent = Intent(context, AetherLockScreenService::class.java).apply {
                    action = ACTION_STOP
                }
                runCatching { context.stopService(intent) }
            }
        }

        fun buildLockScreenIntent(context: Context): Intent =
            Intent(context, LockScreenActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }

        fun launchLockScreenActivity(context: Context) {
            val now = SystemClock.elapsedRealtime()
            if (!AetherLockCoordinator.canAttemptActivityLaunch(now)) return
            AetherLockCoordinator.markActivityLaunchRequested(now)

            val intent = buildLockScreenIntent(context)
            val launchedViaPendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching {
                    val pi = PendingIntent.getActivity(
                        context,
                        2611,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val options = ActivityOptions.makeBasic().apply {
                        setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                            setPendingIntentCreatorBackgroundActivityStartMode(
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                            )
                        }
                    }
                    pi.send(context, 0, null, null, null, null, options.toBundle())
                    true
                }.getOrDefault(false)
            } else {
                false
            }

            if (!launchedViaPendingIntent) {
                runCatching { context.startActivity(intent) }
            }
        }
    }

    private var screenReceiver: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        registerScreenStateReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !AetherLockCoordinator.isLockEnabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        registerScreenStateReceiver()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (AetherLockCoordinator.isLockEnabled) {
            registerScreenStateReceiver()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        unregisterScreenStateReceiver()
        super.onDestroy()
    }

    private fun registerScreenStateReceiver() {
        if (screenReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val pm = getSystemService(POWER_SERVICE) as? PowerManager
                when (action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        // Arm lock state silently while screen turns off; never wake the display back up.
                        AetherLockCoordinator.onScreenOff()
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        val interactive = pm?.isInteractive ?: true
                        if (interactive) {
                            launchLockScreenActivity(this@AetherLockScreenService)
                        }
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        // Covers biometric / smart-unlock waking directly past system keyguard
                        launchLockScreenActivity(this@AetherLockScreenService)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            priority = IntentFilter.SYSTEM_HIGH_PRIORITY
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

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
    }
}
