package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CalendarWidgetStyle
import com.example.model.CuratedArtwork
import com.example.model.CustomPhotoWidget
import com.example.model.DeviceTelemetry
import com.example.model.HomeWidgetPreset
import com.example.model.LauncherConfig
import com.example.model.PhotoWidgetFrameStyle
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.PlayfairDisplayFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos

@Composable
fun HomeAestheticWidgetsSection(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    onCycleArtwork: () -> Unit,
    onOpenStudioWidgets: () -> Unit,
    onEditQuote: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!config.showHomeWidgets || config.homeWidgetPreset == HomeWidgetPreset.MINIMAL_CLOCK) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_aesthetic_widgets"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (config.homeWidgetPreset) {
            HomeWidgetPreset.ORIGIN_ATOMIC -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .weight(1f)
                            .height(82.dp)
                            .clickable(onClick = onOpenStudioWidgets)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = "Weather",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text("19°", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(
                                    text = "Clear Sky",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }

                    BatteryRingWidget(
                        config = config,
                        telemetry = telemetry,
                        onClick = onOpenStudioWidgets,
                        modifier = Modifier.weight(1.25f).height(82.dp),
                        compact = true
                    )
                }
            }

            HomeWidgetPreset.RENAISSANCE_SUITE -> {
                // Row 1: Artwork Pair + Calendar/Telemetry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArtFramePhotoWidget(
                        config = config,
                        overrideArtwork = null,
                        frameStyle = config.photoWidgetFrameStyle,
                        onClick = onCycleArtwork,
                        modifier = Modifier.weight(1f).height(144.dp)
                    )
                    BatteryRingWidget(
                        config = config,
                        telemetry = telemetry,
                        onClick = onOpenStudioWidgets,
                        modifier = Modifier.weight(1f).height(144.dp)
                    )
                }

                // Row 2: Monthly Calendar + Moon Phase Ephemeris
                InteractiveCalendarWidget(
                    config = config,
                    style = config.calendarWidgetStyle,
                    onClick = onOpenStudioWidgets,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WeatherArtTile(
                        config = config,
                        onClick = onCycleArtwork,
                        modifier = Modifier.weight(1f).height(94.dp)
                    )
                    MoonPhaseWidget(
                        config = config,
                        onClick = onOpenStudioWidgets,
                        modifier = Modifier.weight(1.25f).height(94.dp)
                    )
                }
            }

            HomeWidgetPreset.BAROQUE_EDITORIAL -> {
                ParchmentQuoteWidget(
                    quote = config.dailyQuote,
                    onClick = onEditQuote,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArtFramePhotoWidget(
                        config = config,
                        overrideArtwork = null,
                        frameStyle = config.photoWidgetFrameStyle,
                        onClick = onCycleArtwork,
                        modifier = Modifier.weight(1f).height(146.dp)
                    )
                    ArtFramePhotoWidget(
                        config = config,
                        overrideArtwork = CuratedArtwork.GILDED_LANDSCAPE,
                        frameStyle = config.photoWidgetFrameStyle,
                        onClick = onCycleArtwork,
                        modifier = Modifier.weight(1f).height(146.dp)
                    )
                }
                InteractiveCalendarWidget(
                    config = config,
                    style = config.calendarWidgetStyle,
                    onClick = onOpenStudioWidgets,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HomeWidgetPreset.FRESCO_EXPRESSIVE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtFramePhotoWidget(
                        config = config,
                        overrideArtwork = null,
                        frameStyle = PhotoWidgetFrameStyle.SCALLOPED_FLOWER,
                        onClick = onCycleArtwork,
                        modifier = Modifier.weight(1f).aspectRatio(1f)
                    )
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ArtFramePhotoWidget(
                            config = config,
                            overrideArtwork = CuratedArtwork.BAROQUE_ANGEL,
                            frameStyle = PhotoWidgetFrameStyle.CAPSULE_PILL,
                            onClick = onCycleArtwork,
                            modifier = Modifier.fillMaxWidth().height(76.dp)
                        )
                        BatteryRingWidget(
                            config = config,
                            telemetry = telemetry,
                            onClick = onOpenStudioWidgets,
                            modifier = Modifier.fillMaxWidth().height(84.dp),
                            compact = true
                        )
                    }
                }
            }

            HomeWidgetPreset.MINIMAL_CLOCK -> Unit
        }
    }
}

fun resolveWidgetFrameShape(frameStyle: PhotoWidgetFrameStyle): Shape = when (frameStyle) {
    PhotoWidgetFrameStyle.FROSTED_CARD -> RoundedCornerShape(24.dp)
    PhotoWidgetFrameStyle.GILDED_GOLD -> RoundedCornerShape(14.dp)
    PhotoWidgetFrameStyle.SCALLOPED_FLOWER -> ScallopedFlowerShape
    PhotoWidgetFrameStyle.CAPSULE_PILL -> CircleShape
}

@Composable
private fun frameDecorationModifier(frameStyle: PhotoWidgetFrameStyle): Modifier {
    val shape = resolveWidgetFrameShape(frameStyle)
    return when (frameStyle) {
        PhotoWidgetFrameStyle.GILDED_GOLD -> Modifier
            .clip(shape)
            .background(Color(0xFF2B1C0E))
            .border(
                width = 4.dp,
                brush = Brush.linearGradient(
                    listOf(AntiqueGoldLight, AntiqueGoldDark, AntiqueGoldLight, Color(0xFF5D4015))
                ),
                shape = shape
            )
            .padding(5.dp)
            .border(1.2.dp, AntiqueGoldLight.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
        PhotoWidgetFrameStyle.FROSTED_CARD -> Modifier
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.30f), shape)
        PhotoWidgetFrameStyle.SCALLOPED_FLOWER -> Modifier
            .clip(shape)
            .border(1.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.60f), shape)
        PhotoWidgetFrameStyle.CAPSULE_PILL -> Modifier
            .clip(shape)
            .border(1.2.dp, Color.White.copy(alpha = 0.35f), shape)
    }
}

@Composable
fun CustomPhotoWidgetCard(
    widget: CustomPhotoWidget,
    isEditMode: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = resolveWidgetFrameShape(widget.frameStyle)
    val innerClip = if (widget.frameStyle == PhotoWidgetFrameStyle.GILDED_GOLD) RoundedCornerShape(10.dp) else shape
    val customFile = widget.imagePath?.let { File(it) }?.takeIf { it.exists() }
    val artRes = resolveArtworkResId(widget.curatedArtwork)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "custom_widget_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(frameDecorationModifier(widget.frameStyle))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("custom_photo_widget_${widget.id}")
    ) {
        if (customFile != null) {
            AsyncImage(
                model = customFile,
                contentDescription = widget.caption.ifBlank { "Custom photo widget" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(innerClip)
            )
        } else {
            Image(
                painter = painterResource(id = artRes),
                contentDescription = widget.caption.ifBlank { widget.curatedArtwork.title },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(innerClip)
            )
        }

        if (widget.caption.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = widget.caption,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isEditMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onClick,
                    shape = CircleShape,
                    color = Color(0xCC111827),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit custom widget",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Surface(
                    onClick = onRemove,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    modifier = Modifier.size(30.dp).testTag("remove_custom_widget_${widget.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove custom widget",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArtFramePhotoWidget(
    config: LauncherConfig,
    overrideArtwork: CuratedArtwork?,
    frameStyle: PhotoWidgetFrameStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customFile = if (overrideArtwork == null) {
        config.customWidgetPhotoPath?.let { File(it) }?.takeIf { it.exists() }
    } else null

    val artRes = resolveArtworkResId(overrideArtwork ?: config.selectedArtwork)
    val shape = resolveWidgetFrameShape(frameStyle)

    Box(
        modifier = modifier
            .then(frameDecorationModifier(frameStyle))
            .clickable(onClick = onClick)
            .testTag("widget_art_frame")
    ) {
        val innerClip = if (frameStyle == PhotoWidgetFrameStyle.GILDED_GOLD) RoundedCornerShape(10.dp) else shape
        if (customFile != null) {
            AsyncImage(
                model = customFile,
                contentDescription = "Curated widget artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(innerClip)
            )
        } else {
            Image(
                painter = painterResource(id = artRes),
                contentDescription = "Curated painting widget",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(innerClip)
            )
        }
    }
}

@Composable
fun BatteryRingWidget(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        glassIntensity = config.glassIntensity,
        specularBorders = config.specularBorders,
        blendPreset = config.blendPreset,
        modifier = modifier.clickable(onClick = onClick).testTag("widget_battery_ring")
    ) {
        if (compact) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BatteryRingGraphic(percent = telemetry.batteryPercent, ringSize = 44.dp)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "%${telemetry.batteryPercent}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = if (telemetry.isCharging) "Charging" else telemetry.networkLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                BatteryRingGraphic(percent = telemetry.batteryPercent, ringSize = 52.dp)
                Column {
                    Text(
                        text = "%${telemetry.batteryPercent}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                        color = Color.White
                    )
                    Text(
                        text = if (telemetry.isCharging) "Charging" else "${telemetry.networkLabel} • Ready",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryRingGraphic(percent: Int, ringSize: androidx.compose.ui.unit.Dp) {
    val accent = MaterialTheme.colorScheme.primary
    Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 4.5.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = (percent / 100f) * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Icon(
            imageVector = Icons.Rounded.PhoneAndroid,
            contentDescription = "Device battery",
            tint = Color.White,
            modifier = Modifier.size(ringSize * 0.42f)
        )
    }
}

@Composable
fun InteractiveCalendarWidget(
    config: LauncherConfig,
    style: CalendarWidgetStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cal = remember { Calendar.getInstance() }
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthName = remember { SimpleDateFormat("MMMM", Locale.getDefault()).format(Date()) }
    val fullDate = remember { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date()) }
    val yearMonth = remember { SimpleDateFormat("yyyy/MM EEE", Locale.getDefault()).format(Date()) }

    val firstDayOfMonth = remember {
        (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
            .get(Calendar.DAY_OF_WEEK)
    }
    // Monday-first offset (0..6)
    val leadingBlanks = ((firstDayOfMonth - Calendar.MONDAY) + 7) % 7

    if (style == CalendarWidgetStyle.VINTAGE_PARCHMENT) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(ParchmentCream, Color(0xFFE3D3B8), Color(0xFFDFCCB0))
                    )
                )
                .border(1.dp, AntiqueGoldDark.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("widget_calendar_parchment")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.weight(0.75f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = today.toString(),
                        fontFamily = CormorantGaramondFamily,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        fontSize = 44.sp,
                        color = Color(0xFF7B242B)
                    )
                    Text(
                        text = yearMonth,
                        style = MaterialTheme.typography.labelMedium,
                        color = ParchmentInk.copy(alpha = 0.8f)
                    )
                }

                Column(modifier = Modifier.weight(1.35f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = monthName,
                        fontFamily = CormorantGaramondFamily,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF7B242B)
                    )
                    CalendarGridRows(
                        leadingBlanks = leadingBlanks,
                        maxDay = maxDay,
                        today = today,
                        textColor = ParchmentInk,
                        todayBg = Color(0xFF7B242B),
                        todayText = ParchmentCream
                    )
                }
            }
        }
    } else {
        LiquidGlassSurface(
            shape = RoundedCornerShape(24.dp),
            glassIntensity = config.glassIntensity,
            specularBorders = config.specularBorders,
            blendPreset = config.blendPreset,
            modifier = modifier.clickable(onClick = onClick).testTag("widget_calendar_glass")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = fullDate,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = config.activeFocusMode.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "No upcoming alerts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }

                Column(
                    modifier = Modifier.weight(1.2f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = monthName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    CalendarGridRows(
                        leadingBlanks = leadingBlanks,
                        maxDay = maxDay,
                        today = today,
                        textColor = Color.White.copy(alpha = 0.9f),
                        todayBg = MaterialTheme.colorScheme.primary,
                        todayText = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarGridRows(
    leadingBlanks: Int,
    maxDay: Int,
    today: Int,
    textColor: Color,
    todayBg: Color,
    todayText: Color
) {
    val headers = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        headers.forEach { d ->
            Text(
                text = d,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = textColor.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
    val totalCells = leadingBlanks + maxDay
    val rows = (totalCells + 6) / 7
    for (r in 0 until rows) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (c in 0 until 7) {
                val cellIndex = r * 7 + c
                val dayNum = cellIndex - leadingBlanks + 1
                if (dayNum in 1..maxDay) {
                    val isToday = dayNum == today
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 0.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(if (isToday) todayBg else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayNum.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (isToday) todayText else textColor
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun WeatherArtTile(
    config: LauncherConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_art_sunbeams),
            contentDescription = "Weather mood",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .padding(12.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.WbSunny, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text("19°", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
        }
    }
}

@Composable
fun MoonPhaseWidget(
    config: LauncherConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (phaseName, ageDays, illuminationPct) = remember { computeLunarMetrics() }

    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        glassIntensity = config.glassIntensity,
        specularBorders = config.specularBorders,
        blendPreset = config.blendPreset,
        modifier = modifier.clickable(onClick = onClick).testTag("widget_moon_phase")
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Lunar disc
            Canvas(modifier = Modifier.size(46.dp)) {
                drawCircle(color = Color(0xFF13151B))
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    style = Stroke(width = 1.dp.toPx())
                )
                val litFraction = illuminationPct / 100f
                drawArc(
                    color = Color(0xFFEBD9B4),
                    startAngle = -90f,
                    sweepAngle = 180f * litFraction.coerceIn(0.08f, 1f),
                    useCenter = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = phaseName,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format(Locale.US, "%.1f d • %d%% illum", ageDays, illuminationPct),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Text(
                    text = "Rise 6:18 • Set 17:42",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun ParchmentQuoteWidget(
    quote: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(ParchmentCream, Color(0xFFE5D7C0))
                )
            )
            .border(1.dp, AntiqueGoldDark.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("widget_parchment_quote")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = quote,
                fontFamily = PlayfairDisplayFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = ParchmentInk,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit quote",
                tint = ParchmentInk.copy(alpha = 0.45f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

private fun computeLunarMetrics(): Triple<String, Float, Int> {
    // Synodic month reference: Jan 6, 2000 18:14 UTC (~947182440000 ms)
    val synodicDays = 29.53058867
    val refMs = 947182440000L
    val daysSince = (System.currentTimeMillis() - refMs) / 86_400_000.0
    val age = ((daysSince % synodicDays) + synodicDays) % synodicDays
    val phaseAngle = (age / synodicDays) * 2.0 * Math.PI
    val illum = (((1.0 - cos(phaseAngle)) / 2.0) * 100.0).toInt().coerceIn(0, 100)
    val name = when {
        age < 1.8 || age > 27.7 -> "New Moon"
        age < 6.4 -> "Waxing Crescent"
        age < 8.4 -> "First Quarter"
        age < 13.8 -> "Waxing Gibbous"
        age < 15.8 -> "Full Moon"
        age < 21.1 -> "Waning Gibbous"
        age < 23.1 -> "Last Quarter"
        else -> "Waning Crescent"
    }
    return Triple(name, age.toFloat(), illum)
}
