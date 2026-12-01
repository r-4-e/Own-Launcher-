package com.example.data

import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.DeviceTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class InstalledAppsRepository(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private var torchCameraId: String? = null

    init {
        discoverTorchCamera()
    }

    private fun discoverTorchCamera() {
        runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            torchCameraId = cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }
    }

    suspend fun loadInstalledApps(customLabels: Map<String, String>): Pair<List<AppEntry>, Map<String, ImageBitmap>> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(mainIntent, 0)
                }
            }.getOrDefault(emptyList())

            val seenPackages = HashSet<String>()
            val apps = mutableListOf<AppEntry>()
            val icons = HashMap<String, ImageBitmap>()

            for (info in resolveInfos) {
                val activityInfo = info.activityInfo ?: continue
                val pkg = activityInfo.packageName ?: continue
                if (pkg == context.packageName || !seenPackages.add(pkg)) continue

                val label = runCatching {
                    info.loadLabel(pm)?.toString()?.trim()
                }.getOrNull().orEmpty().ifEmpty { pkg }

                val appInfo = activityInfo.applicationInfo
                val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val category = resolveCategory(pkg, label, appInfo)

                val entry = AppEntry(
                    packageName = pkg,
                    activityName = activityInfo.name ?: pkg,
                    label = label,
                    customLabel = customLabels[pkg],
                    category = category,
                    isSystemApp = isSystem
                )
                apps.add(entry)

                val cached = iconCache[pkg]
                if (cached != null) {
                    icons[pkg] = cached
                } else {
                    runCatching {
                        val drawable = info.loadIcon(pm)
                        val bmp = drawableToBitmap(drawable)
                        iconCache[pkg] = bmp
                        icons[pkg] = bmp
                    }
                }
            }

            apps.sortBy { it.displayName.lowercase() }
            apps to icons
        }

    private fun resolveCategory(pkg: String, label: String, appInfo: ApplicationInfo?): AppCategory {
        if (appInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_GAME,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.CREATIVITY
                ApplicationInfo.CATEGORY_MAPS -> return AppCategory.UTILITIES
            }
        }
        val lower = "$pkg $label".lowercase()
        return when {
            listOf("dialer", "phone", "messaging", "sms", "mms", "chat", "whatsapp", "telegram", "discord", "instagram", "twitter", "mail", "gmail", "contacts").any { it in lower } ->
                AppCategory.SOCIAL
            listOf("calendar", "docs", "sheets", "drive", "notes", "keep", "tasks", "slack", "notion", "office", "clock", "deskclock").any { it in lower } ->
                AppCategory.PRODUCTIVITY
            listOf("music", "spotify", "youtube", "video", "player", "netflix", "podcast", "radio", "game", "play").any { it in lower } ->
                AppCategory.MEDIA
            listOf("camera", "gallery", "photos", "draw", "edit", "studio").any { it in lower } ->
                AppCategory.CREATIVITY
            listOf("settings", "system", "android", "terminal", "webview").any { it in lower } ->
                AppCategory.SYSTEM
            else -> AppCategory.UTILITIES
        }
    }

    private fun drawableToBitmap(drawable: Drawable): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            val bmp = drawable.bitmap
            val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bmp.config == Bitmap.Config.HARDWARE
            if (!isHardware) {
                return bmp.asImageBitmap()
            }
        }
        val size = 128
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    fun launchApp(packageName: String): Boolean {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun isDefaultLauncher(): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    return@runCatching roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                }
            }
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)
    }

    fun getRequestDefaultLauncherIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null &&
                    roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                }
            }
        }
        return null
    }

    fun openDefaultLauncherSettings() {
        val candidates = listOf(
            Settings.ACTION_HOME_SETTINGS,
            Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
            Settings.ACTION_SETTINGS
        )
        for (action in candidates) {
            val opened = runCatching {
                val intent = Intent(action).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (opened) return
        }
    }

    fun openSystemSettings(action: String = Settings.ACTION_SETTINGS) {
        val opened = runCatching {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened && action != Settings.ACTION_SETTINGS) {
            runCatching {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }

    fun openCameraApp() {
        runCatching {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            openSystemSettings(Settings.ACTION_DEVICE_INFO_SETTINGS)
        }
    }

    fun openWebSearch(query: String) {
        runCatching {
            val url = "https://www.google.com/search?q=${Uri.encode(query)}"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openMapsSearch(query: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            openWebSearch("$query map")
        }
    }

    fun openDialer(number: String) {
        runCatching {
            val cleaned = number.filter { it.isDigit() || it == '+' }
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun applyToSystemWallpaper(resId: Int?, filePath: String?): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val bitmap = decodeWallpaperBitmap(resId, filePath) ?: return@withContext false
            wm.setBitmap(bitmap)
            bitmap.recycle()
            true
        }.getOrDefault(false)
    }

    suspend fun applyToSystemLockWallpaper(resId: Int?, filePath: String?): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val bitmap = decodeWallpaperBitmap(resId, filePath) ?: return@withContext false
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
            } else {
                wm.setBitmap(bitmap)
            }
            bitmap.recycle()
            true
        }.getOrDefault(false)
    }

    private fun decodeWallpaperBitmap(resId: Int?, filePath: String?): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        when {
            !filePath.isNullOrBlank() && File(filePath).exists() -> BitmapFactory.decodeFile(filePath, opts)
            resId != null -> BitmapFactory.decodeResource(context.resources, resId, opts)
            else -> return null
        }
        val maxEdge = 2200
        var sample = 1
        if (opts.outWidth > maxEdge || opts.outHeight > maxEdge) {
            val halfW = opts.outWidth / 2
            val halfH = opts.outHeight / 2
            while ((halfW / sample) >= maxEdge || (halfH / sample) >= maxEdge) {
                sample *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return when {
            !filePath.isNullOrBlank() && File(filePath).exists() -> BitmapFactory.decodeFile(filePath, decodeOpts)
            resId != null -> BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
            else -> null
        }
    }

    suspend fun extractWallpaperPalette(resId: Int?, filePath: String?): Pair<Long, Long>? = withContext(Dispatchers.IO) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            when {
                !filePath.isNullOrBlank() && File(filePath).exists() -> BitmapFactory.decodeFile(filePath, opts)
                resId != null -> BitmapFactory.decodeResource(context.resources, resId, opts)
                else -> return@withContext null
            }
            val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            val sample = (maxDim / 96).coerceAtLeast(1)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = when {
                !filePath.isNullOrBlank() && File(filePath).exists() -> BitmapFactory.decodeFile(filePath, decodeOpts)
                resId != null -> BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
                else -> null
            } ?: return@withContext null

            val scaled = Bitmap.createScaledBitmap(raw, 40, 40, true)
            if (scaled != raw) raw.recycle()

            val buckets = FloatArray(12)
            val hueSums = FloatArray(12)
            val satSums = FloatArray(12)
            val counts = IntArray(12)
            val hsv = FloatArray(3)
            var neutralWeight = 0f

            for (y in 0 until scaled.height) {
                for (x in 0 until scaled.width) {
                    val pixel = scaled.getPixel(x, y)
                    android.graphics.Color.colorToHSV(pixel, hsv)
                    val h = hsv[0]
                    val s = hsv[1]
                    val v = hsv[2]
                    if (v < 0.10f) continue
                    if (s < 0.14f) {
                        neutralWeight += 0.25f
                        continue
                    }
                    val bucket = ((h / 30f).toInt()).coerceIn(0, 11)
                    val weight = s * (0.45f + 0.55f * (1f - kotlin.math.abs(v - 0.58f)))
                    buckets[bucket] += weight
                    hueSums[bucket] += h * weight
                    satSums[bucket] += s * weight
                    counts[bucket]++
                }
            }
            scaled.recycle()

            val bestBucket = buckets.indices.maxByOrNull { buckets[it] } ?: 0
            if (buckets[bestBucket] <= 0.1f && neutralWeight > 0f) {
                // Monochrome wallpaper fallback: crisp silver-ice & slate
                return@withContext 0xFFE2E8F0L to 0xFF94A3B8L
            }

            fun toVibrantArgb(bucketIdx: Int, fallbackHueShift: Float = 0f): Long {
                val w = buckets[bucketIdx].coerceAtLeast(0.001f)
                val avgHue = if (counts[bucketIdx] > 0) (hueSums[bucketIdx] / w) else ((bucketIdx * 30f + 15f + fallbackHueShift) % 360f)
                val avgSat = if (counts[bucketIdx] > 0) (satSums[bucketIdx] / w).coerceIn(0.45f, 0.86f) else 0.62f
                val luminousHsv = floatArrayOf((avgHue + fallbackHueShift) % 360f, avgSat, 0.92f)
                val argbInt = android.graphics.Color.HSVToColor(255, luminousHsv)
                return argbInt.toLong() and 0xFFFFFFFFL
            }

            val primaryArgb = toVibrantArgb(bestBucket)
            val secondaryBucket = buckets.indices
                .filter { idx ->
                    val dist = kotlin.math.abs(idx - bestBucket)
                    val wrapDist = minOf(dist, 12 - dist)
                    wrapDist >= 2 && buckets[idx] > buckets[bestBucket] * 0.28f
                }
                .maxByOrNull { buckets[it] }

            val secondaryArgb = if (secondaryBucket != null) {
                toVibrantArgb(secondaryBucket)
            } else {
                toVibrantArgb(bestBucket, fallbackHueShift = 38f)
            }

            primaryArgb to secondaryArgb
        }.getOrNull()
    }

    fun toggleTorch(enable: Boolean): Boolean {
        val id = torchCameraId ?: return false
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cameraManager.setTorchMode(id, enable)
            true
        }.getOrDefault(false)
    }

    fun setMediaVolume(volume: Int) {
        runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume.coerceIn(0, max), 0)
        }
    }

    suspend fun readTelemetry(currentTorchEnabled: Boolean): DeviceTelemetry = withContext(Dispatchers.IO) {
        val (pct, charging) = runCatching {
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val p = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 85
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val ch = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            p to ch
        }.getOrDefault(85 to false)

        val (usedGb, totalGb) = runCatching {
            val statFs = StatFs(Environment.getDataDirectory().path)
            val totalBytes = statFs.totalBytes.toFloat()
            val availBytes = statFs.availableBytes.toFloat()
            val tGb = totalBytes / (1024f * 1024f * 1024f)
            val uGb = (totalBytes - availBytes) / (1024f * 1024f * 1024f)
            uGb to tGb
        }.getOrDefault(42f to 128f)

        val (online, netLabel) = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = cm?.activeNetwork
            val caps = cm?.getNetworkCapabilities(activeNetwork)
            val isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val label = when {
                caps == null -> "Offline"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Connected"
            }
            isOnline to label
        }.getOrDefault(true to "Wi-Fi")

        val (curVol, maxVol) = runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val c = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7
            val m = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
            c to m
        }.getOrDefault(7 to 15)

        DeviceTelemetry(
            batteryPercent = pct,
            isCharging = charging,
            storageUsedGb = usedGb,
            storageTotalGb = totalGb,
            isNetworkOnline = online,
            networkLabel = netLabel,
            mediaVolume = curVol,
            mediaMaxVolume = maxVol,
            torchAvailable = torchCameraId != null,
            torchEnabled = currentTorchEnabled
        )
    }

    suspend fun persistPickedWallpaper(uri: Uri): String? =
        persistPickedImage(uri, "custom_wallpaper_", replaceExistingPrefix = true)

    suspend fun persistPickedLockWallpaper(uri: Uri): String? =
        persistPickedImage(uri, "custom_lock_wallpaper_", replaceExistingPrefix = true)

    suspend fun persistPickedImage(
        uri: Uri,
        prefix: String,
        replaceExistingPrefix: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val uniqueId = java.util.UUID.randomUUID().toString().take(8)
            val dest = File(context.filesDir, "${prefix}${System.currentTimeMillis()}_${uniqueId}.jpg")
            if (replaceExistingPrefix) {
                context.filesDir.listFiles { _, name -> name.startsWith(prefix) }
                    ?.forEach { it.delete() }
            }

            val decodedDownscaled = runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxEdge = 1600
                var sample = 1
                if (boundsOpts.outWidth > maxEdge || boundsOpts.outHeight > maxEdge) {
                    val halfW = boundsOpts.outWidth / 2
                    val halfH = boundsOpts.outHeight / 2
                    while ((halfW / sample) >= maxEdge || (halfH / sample) >= maxEdge) {
                        sample *= 2
                    }
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }.getOrNull()

            if (decodedDownscaled != null) {
                FileOutputStream(dest).use { out ->
                    decodedDownscaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                decodedDownscaled.recycle()
            } else {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                }
            }

            dest.takeIf { it.exists() && it.length() > 0L }?.absolutePath
        }.getOrNull()
    }

    fun deleteStoredFileIfUnused(path: String?, inUsePaths: Set<String>) {
        if (path.isNullOrBlank() || path in inUsePaths) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == context.filesDir.absolutePath) {
                file.delete()
            }
        }
    }
}
