package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import com.example.MainActivity
import com.example.R
import kotlin.math.abs

class AetherFloatingOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.example.aether.ACTION_START_OVERLAY"
        const val ACTION_STOP = "com.example.aether.ACTION_STOP_OVERLAY"
        private const val CHANNEL_ID = "aether_assistive_overlay"
        private const val NOTIFICATION_ID = 2606

        fun sync(context: Context, enabled: Boolean) {
            val canDraw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else true
            if (enabled && canDraw) {
                val intent = Intent(context, AetherFloatingOverlayService::class.java).apply {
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
                val intent = Intent(context, AetherFloatingOverlayService::class.java).apply {
                    action = ACTION_STOP
                }
                runCatching { context.stopService(intent) }
            }
        }
    }

    private var windowManager: WindowManager? = null
    private var assistiveOrb: FrameLayout? = null
    private var isAdded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        ensureOverlayAttached()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        removeOverlays()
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
        val pendingIntent = PendingIntent.getActivity(this, 0, launchIntent, piFlags)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Aether AssistiveTouch Overlay",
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
            .setContentTitle("Aether AssistiveTouch")
            .setContentText("Floating Control Center shortcut active")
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

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    private fun ensureOverlayAttached() {
        if (isAdded) return
        val canDraw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(this) else true
        if (!canDraw) return

        val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val orbContainer = FrameLayout(this).apply {
            val sizePx = dp(52)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(0xBB101624.toInt())
                setStroke(dp(1), 0x55FFFFFF)
            }
            alpha = 0.78f
            val innerRing = View(this@AetherFloatingOverlayService).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0x55FFFFFF)
                    setStroke(dp(2), 0x88FFFFFF.toInt())
                }
            }
            val innerParams = FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER)
            addView(innerRing, innerParams)
            layoutParams = FrameLayout.LayoutParams(sizePx, sizePx)
        }

        val orbParams = WindowManager.LayoutParams(
            dp(52),
            dp(52),
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = resources.displayMetrics.widthPixels - dp(68)
            y = resources.displayMetrics.heightPixels / 2
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        orbContainer.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = orbParams.x
                    initialY = orbParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    orbContainer.alpha = 1f
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    orbParams.x = (initialX + dx).coerceIn(0, resources.displayMetrics.widthPixels - dp(52))
                    orbParams.y = (initialY + dy).coerceIn(dp(24), resources.displayMetrics.heightPixels - dp(96))
                    runCatching { wm.updateViewLayout(orbContainer, orbParams) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    orbContainer.alpha = 0.78f
                    if (!moved) {
                        openAetherControlCenter()
                    } else {
                        val screenW = resources.displayMetrics.widthPixels
                        orbParams.x = if (orbParams.x + dp(26) < screenW / 2) dp(12) else screenW - dp(64)
                        runCatching { wm.updateViewLayout(orbContainer, orbParams) }
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(orbContainer, orbParams)
            assistiveOrb = orbContainer
            isAdded = true
        }
    }

    private fun openAetherControlCenter() {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = "com.example.aether.OPEN_CONTROL_CENTER"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
    }

    private fun removeOverlays() {
        if (!isAdded) return
        val wm = windowManager
        runCatching { assistiveOrb?.let { wm?.removeViewImmediate(it) } }
        assistiveOrb = null
        isAdded = false
    }
}
