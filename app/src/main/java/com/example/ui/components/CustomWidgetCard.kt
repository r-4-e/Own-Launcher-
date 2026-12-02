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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.CalendarWidgetStyle
import com.example.model.ClockWidgetVariant
import com.example.model.CustomPhotoWidget
import com.example.model.DeviceTelemetry
import com.example.model.FocusTimerState
import com.example.model.HomeWidgetType
import com.example.model.LauncherConfig
import com.example.model.LiveSystemActivity
import com.example.model.WidgetSizeSpan
import com.example.model.WidgetSurfaceStyle
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.DarkParchmentElevated
import com.example.ui.theme.DarkParchmentInk
import com.example.ui.theme.DarkParchmentSurface
import com.example.ui.theme.PlayfairDisplayFamily
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val VintageParchmentBgBrush = Brush.linearGradient(listOf(DarkParchmentSurface, DarkParchmentElevated))
private val GildedGoldBorderBrush = Brush.linearGradient(listOf(AntiqueGoldLight, AntiqueGoldDark, AntiqueGoldLight))
private val DarkFrostBgBrush = Brush.linearGradient(listOf(Color(0xDA0B101C), Color(0xEA121A2B)))
private val LegacyGoldBorderBrush = Brush.linearGradient(listOf(AntiqueGoldLight, AntiqueGoldDark, AntiqueGoldLight, Color(0xFF5D4015)))
private val LegacyCaptionScrimBrush = Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)))

fun resolveWidgetSurfaceShape(
    surfaceStyle: WidgetSurfaceStyle,
    cornerRadiusDp: Float = 24f
): Shape = when (surfaceStyle) {
    WidgetSurfaceStyle.GILDED_GOLD -> RoundedCornerShape(14.dp)
    WidgetSurfaceStyle.SCALLOPED_FLOWER -> ScallopedFlowerShape
    WidgetSurfaceStyle.CAPSULE_PILL -> CircleShape
    else -> RoundedCornerShape(cornerRadiusDp.coerceIn(12f, 34f).dp)
}

@Composable
fun CustomPhotoWidgetCard(
    widget: CustomPhotoWidget,
    isEditMode: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    config: LauncherConfig = LocalAetherVisualConfig.current,
    telemetry: DeviceTelemetry = DeviceTelemetry(),
    liveActivity: LiveSystemActivity = LiveSystemActivity(),
    timerState: FocusTimerState = FocusTimerState(),
    onUpdateWidgetInline: ((CustomPhotoWidget) -> Unit)? = null,
    onToggleMediaPlay: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null
) {
    if (widget.widgetType == HomeWidgetType.PHOTO) {
        LegacyPhotoWidgetCard(
            widget = widget,
            isEditMode = isEditMode,
            onClick = onClick,
            onRemove = onRemove,
            onMoveEarlier = onMoveEarlier,
            onMoveLater = onMoveLater,
            cornerRadiusDp = config.glassCornerRadiusDp,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val shape = remember(widget.surfaceStyle, config.glassCornerRadiusDp) {
        resolveWidgetSurfaceShape(widget.surfaceStyle, config.glassCornerRadiusDp)
    }
    val accentColor = widget.accentHex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val isParchment = widget.surfaceStyle == WidgetSurfaceStyle.VINTAGE_PARCHMENT
    val textColor = if (isParchment) DarkParchmentInk else Color.White
    val secondaryTextColor = if (isParchment) DarkParchmentInk.copy(alpha = 0.76f) else Color.White.copy(alpha = 0.72f)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && config.animationsEnabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "rich_widget_scale"
    )

    val styleDecoration = remember(widget.surfaceStyle, shape, accentColor) {
        when (widget.surfaceStyle) {
            WidgetSurfaceStyle.VINTAGE_PARCHMENT -> Modifier
                .clip(shape)
                .background(VintageParchmentBgBrush)
                .border(1.2.dp, AntiqueGoldLight.copy(alpha = 0.34f), shape)
            WidgetSurfaceStyle.GILDED_GOLD -> Modifier
                .clip(shape)
                .background(Color(0xFF21160E))
                .border(3.5.dp, GildedGoldBorderBrush, shape)
            WidgetSurfaceStyle.DARK_FROST -> Modifier
                .clip(shape)
                .background(DarkFrostBgBrush)
                .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            WidgetSurfaceStyle.TINTED_GLASS -> Modifier
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(accentColor.copy(alpha = 0.42f), accentColor.copy(alpha = 0.20f))
                    )
                )
                .border(1.1.dp, accentColor.copy(alpha = 0.65f), shape)
            else -> Modifier
        }
    }

    val containerModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(styleDecoration)

    Box(
        modifier = containerModifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("custom_photo_widget_${widget.id}")
    ) {
        val innerContent: @Composable () -> Unit = {
            Box(modifier = Modifier.fillMaxSize()) {
                val bgFile = remember(widget.imagePath) {
                    widget.imagePath?.let { File(it) }?.takeIf { it.exists() }
                }
                if (bgFile != null) {
                    val request = remember(bgFile, context) {
                        ImageRequest.Builder(context)
                            .data(bgFile)
                            .size(640)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(shape)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = if (isParchment) 0.25f else 0.44f))
                    )
                }
                when (widget.widgetType) {
                    HomeWidgetType.CALENDAR -> ModularCalendarContent(
                        widget = widget,
                        config = config,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor
                    )
                    HomeWidgetType.WEATHER -> ModularWeatherContent(
                        widget = widget,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor
                    )
                    HomeWidgetType.CLOCK -> ModularClockContent(
                        widget = widget,
                        use24Hour = config.use24HourClock,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor
                    )
                    HomeWidgetType.BATTERY -> ModularBatteryContent(
                        widget = widget,
                        telemetry = telemetry,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor
                    )
                    HomeWidgetType.NOTES -> ModularChecklistContent(
                        widget = widget,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor,
                        onToggleLine = { updatedSubtitle ->
                            onUpdateWidgetInline?.invoke(widget.copy(customSubtitle = updatedSubtitle))
                        }
                    )
                    HomeWidgetType.COUNTDOWN -> ModularCountdownContent(
                        widget = widget,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor
                    )
                    HomeWidgetType.QUOTE -> ModularQuoteContent(
                        widget = widget,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor
                    )
                    HomeWidgetType.MOON_PHASE -> ModularMoonContent(
                        widget = widget,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor
                    )
                    HomeWidgetType.MEDIA_FOCUS -> ModularMediaContent(
                        widget = widget,
                        liveActivity = liveActivity,
                        timerState = timerState,
                        accent = accentColor,
                        textColor = if (bgFile != null) Color.White else textColor,
                        secondaryColor = if (bgFile != null) Color.White.copy(alpha = 0.78f) else secondaryTextColor,
                        onToggleMediaPlay = onToggleMediaPlay,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious
                    )
                    HomeWidgetType.PHOTO -> Unit
                }

                if (isEditMode) {
                    WidgetEditControlsOverlay(
                        widgetId = widget.id,
                        onMoveEarlier = onMoveEarlier,
                        onMoveLater = onMoveLater,
                        onEdit = onClick,
                        onRemove = onRemove,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
        }

        if (widget.surfaceStyle in listOf(
                WidgetSurfaceStyle.CLEAR_GLASS,
                WidgetSurfaceStyle.SCALLOPED_FLOWER,
                WidgetSurfaceStyle.CAPSULE_PILL
            )
        ) {
            LiquidGlassSurface(
                shape = shape,
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                accentGlow = accentColor,
                modifier = Modifier.fillMaxSize()
            ) {
                innerContent()
            }
        } else {
            innerContent()
        }
    }
}

@Composable
private fun LegacyPhotoWidgetCard(
    widget: CustomPhotoWidget,
    isEditMode: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    cornerRadiusDp: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val surface = widget.surfaceStyle
    val shape = remember(surface, cornerRadiusDp) { resolveWidgetSurfaceShape(surface, cornerRadiusDp) }
    val innerClip = if (surface == WidgetSurfaceStyle.GILDED_GOLD) RoundedCornerShape(10.dp) else shape
    val customFile = remember(widget.imagePath) {
        widget.imagePath?.let { File(it) }?.takeIf { it.exists() }
    }
    val artRes = resolveArtworkResId(widget.curatedArtwork)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "custom_widget_scale"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val frameMod = remember(surface, shape, primaryColor) {
        when (surface) {
            WidgetSurfaceStyle.GILDED_GOLD -> Modifier
                .clip(shape)
                .background(Color(0xFF2B1C0E))
                .border(width = 4.dp, brush = LegacyGoldBorderBrush, shape = shape)
                .padding(5.dp)
                .border(1.2.dp, AntiqueGoldLight.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            WidgetSurfaceStyle.SCALLOPED_FLOWER -> Modifier
                .clip(shape)
                .border(1.6.dp, primaryColor.copy(alpha = 0.65f), shape)
            WidgetSurfaceStyle.CAPSULE_PILL -> Modifier
                .clip(shape)
                .border(1.2.dp, Color.White.copy(alpha = 0.35f), shape)
            else -> Modifier
                .clip(shape)
                .border(1.dp, Color.White.copy(alpha = 0.30f), shape)
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(frameMod)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .testTag("custom_photo_widget_${widget.id}")
    ) {
        if (customFile != null) {
            val request = remember(customFile, context) {
                ImageRequest.Builder(context)
                    .data(customFile)
                    .size(640)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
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

        val labelText = widget.caption.ifBlank { widget.customTitle }
        if (labelText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(LegacyCaptionScrimBrush)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isEditMode) {
            WidgetEditControlsOverlay(
                widgetId = widget.id,
                onMoveEarlier = onMoveEarlier,
                onMoveLater = onMoveLater,
                onEdit = onClick,
                onRemove = onRemove,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }
}

@Composable
private fun WidgetEditControlsOverlay(
    widgetId: String,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (onMoveEarlier != null) {
            Surface(
                onClick = onMoveEarlier,
                shape = CircleShape,
                color = Color(0xCC111827),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier.size(28.dp).testTag("move_earlier_widget_$widgetId")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move widget earlier", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
        if (onMoveLater != null) {
            Surface(
                onClick = onMoveLater,
                shape = CircleShape,
                color = Color(0xCC111827),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier.size(28.dp).testTag("move_later_widget_$widgetId")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move widget later", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
        Surface(
            onClick = onEdit,
            shape = CircleShape,
            color = Color(0xCC111827),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit widget", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
        Surface(
            onClick = onRemove,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
            modifier = Modifier.size(28.dp).testTag("remove_custom_widget_$widgetId")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove widget", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun ModularCalendarContent(
    widget: CustomPhotoWidget,
    config: LauncherConfig,
    accent: Color,
    textColor: Color,
    secondaryColor: Color
) {
    val cal = remember { Calendar.getInstance() }
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthName = remember { SimpleDateFormat("MMMM", Locale.getDefault()).format(Date()) }
    val dayOfWeek = remember { SimpleDateFormat("EEEE", Locale.getDefault()).format(Date()) }
    val firstDayOfMonth = remember {
        (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.get(Calendar.DAY_OF_WEEK)
    }
    val leadingBlanks = ((firstDayOfMonth - Calendar.MONDAY) + 7) % 7
    val agendaNote = widget.customSubtitle.ifBlank { widget.caption.ifBlank { "No scheduled conflicts" } }
    val headerLabel = widget.customTitle.ifBlank { dayOfWeek }

    if (widget.sizeSpan.spanRows == 1) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = today.toString(),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(headerLabel, style = MaterialTheme.typography.labelSmall, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (widget.sizeSpan.spanCols > 1) {
                    Text("$monthName • $agendaNote", style = MaterialTheme.typography.labelMedium, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    } else if (widget.sizeSpan.spanCols <= 2) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = accent, modifier = Modifier.size(15.dp))
                Text(
                    text = headerLabel.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = today.toString(),
                fontFamily = if (widget.surfaceStyle == WidgetSurfaceStyle.VINTAGE_PARCHMENT) CormorantGaramondFamily else MaterialTheme.typography.displayMedium.fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 44.sp,
                color = textColor
            )
            Text(
                text = "$monthName • $agendaNote",
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(0.95f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = headerLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = "$monthName $today",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )
                Text(
                    text = agendaNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = config.activeFocusMode.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            Column(
                modifier = Modifier.weight(1.25f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val headers = listOf("M", "T", "W", "T", "F", "S", "S")
                Row(modifier = Modifier.fillMaxWidth()) {
                    headers.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = secondaryColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                val totalCells = leadingBlanks + maxDay
                val rows = (totalCells + 6) / 7
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val dayNum = (r * 7 + c) - leadingBlanks + 1
                            if (dayNum in 1..maxDay) {
                                val isToday = dayNum == today
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (isToday) accent else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (isToday) Color.Black else textColor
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
        }
    }
}

@Composable
private fun ModularWeatherContent(
    widget: CustomPhotoWidget,
    accent: Color,
    textColor: Color,
    secondaryColor: Color
) {
    val city = widget.customTitle.ifBlank { "Local Weather" }
    val conditionAndUnit = widget.customSubtitle.ifBlank { "Clear Sky • 19°C" }
    val tempDisplay = Regex("""-?\d+°[CF]?""").find(conditionAndUnit)?.value ?: "19°"
    val condLabel = conditionAndUnit.replace(tempDisplay, "").trim(' ', '•', '-')
        .ifBlank { "Clear Sky" }

    if (widget.sizeSpan.spanRows == 1) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.WbSunny, contentDescription = "Weather", tint = accent, modifier = Modifier.size(20.dp))
            Text(tempDisplay, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = textColor)
            if (widget.sizeSpan.spanCols > 1) {
                Text("$city • $condLabel", style = MaterialTheme.typography.labelSmall, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    } else if (widget.sizeSpan.spanCols <= 2) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.WbSunny, contentDescription = "Weather", tint = accent, modifier = Modifier.size(22.dp))
                Text(city, style = MaterialTheme.typography.labelSmall, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(tempDisplay, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = textColor)
            Text(condLabel, style = MaterialTheme.typography.labelMedium, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(city, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = textColor)
                Text(condLabel, style = MaterialTheme.typography.bodyMedium, color = secondaryColor)
                Text("H: 23°  L: 13°", style = MaterialTheme.typography.labelSmall, color = accent)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.WbSunny, contentDescription = "Weather", tint = accent, modifier = Modifier.size(38.dp))
                Text(tempDisplay, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = textColor)
            }
        }
    }
}

@Composable
private fun ModularClockContent(
    widget: CustomPhotoWidget,
    use24Hour: Boolean,
    accent: Color,
    textColor: Color,
    secondaryColor: Color
) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            val delayMs = (60_000L - (System.currentTimeMillis() % 60_000L)).coerceIn(1_000L, 60_000L)
            delay(delayMs)
        }
    }
    val city = widget.customTitle.ifBlank { "Local Time" }
    val offsetHours = widget.customSubtitle.trim().toIntOrNull()
    val tz = remember(offsetHours) {
        if (offsetHours != null) {
            val sign = if (offsetHours >= 0) "+" else ""
            TimeZone.getTimeZone("GMT$sign$offsetHours")
        } else TimeZone.getDefault()
    }
    val hourFmt = remember(use24Hour, tz) {
        SimpleDateFormat(if (use24Hour) "HH" else "hh", Locale.getDefault()).apply { timeZone = tz }
    }
    val minFmt = remember(tz) { SimpleDateFormat("mm", Locale.getDefault()).apply { timeZone = tz } }
    val timeFmt = remember(use24Hour, tz) {
        SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", Locale.getDefault()).apply { timeZone = tz }
    }
    val dateFmt = remember(tz) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).apply { timeZone = tz }
    }
    val cal = remember(now, tz) { Calendar.getInstance(tz).apply { time = now } }

    if (widget.sizeSpan.spanRows == 1) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = timeFmt.format(now),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )
                if (widget.sizeSpan.spanCols > 1) {
                    Text(
                        text = "${dateFmt.format(now)} • $city",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (widget.sizeSpan.spanCols >= 4) {
                Text(city, style = MaterialTheme.typography.labelMedium, color = accent)
            }
        }
        return
    }

    when (widget.clockVariant) {
        ClockWidgetVariant.STACKED_BOLD -> {
            val hours = hourFmt.format(now)
            val mins = minFmt.format(now)
            if (widget.sizeSpan.spanCols <= 2) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = hours,
                            fontSize = 54.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-2).sp,
                            color = secondaryColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = mins,
                            fontSize = 54.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-2).sp,
                            color = textColor
                        )
                    }
                    if (widget.customTitle.isNotBlank()) {
                        Text(
                            text = widget.customTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(hours, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp, color = secondaryColor)
                        Text(mins, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp, color = textColor)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(city, style = MaterialTheme.typography.labelLarge, color = accent)
                        Text(dateFmt.format(now), style = MaterialTheme.typography.bodyMedium, color = textColor)
                        Text(tz.displayName, style = MaterialTheme.typography.labelSmall, color = secondaryColor, maxLines = 1)
                    }
                }
            }
        }
        ClockWidgetVariant.DIGITAL_GLASS, ClockWidgetVariant.EDITORIAL_SERIF -> {
            val isSerif = widget.clockVariant == ClockWidgetVariant.EDITORIAL_SERIF
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = if (widget.sizeSpan.spanCols <= 2) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Text(city, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
                Text(
                    text = timeFmt.format(now),
                    fontFamily = if (isSerif) PlayfairDisplayFamily else MaterialTheme.typography.displaySmall.fontFamily,
                    fontStyle = if (isSerif) FontStyle.Italic else FontStyle.Normal,
                    fontSize = if (widget.sizeSpan.spanCols <= 2) 32.sp else 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1
                )
                Text(dateFmt.format(now), style = MaterialTheme.typography.labelSmall, color = secondaryColor, maxLines = 1)
            }
        }
        ClockWidgetVariant.ANALOG_DIAL -> {
            if (widget.sizeSpan.spanCols <= 2) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(city, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
                    Canvas(modifier = Modifier.size(66.dp)) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(color = textColor.copy(alpha = 0.08f), radius = r)
                        drawCircle(color = textColor.copy(alpha = 0.30f), radius = r, style = Stroke(width = 1.5.dp.toPx()))
                        val hour = (cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f)
                        val minute = cal.get(Calendar.MINUTE).toFloat()
                        val hAng = (hour * 30f - 90f) * (PI / 180f)
                        val mAng = (minute * 6f - 90f) * (PI / 180f)
                        drawLine(
                            color = textColor,
                            start = c,
                            end = Offset(c.x + (r * 0.50f) * cos(hAng).toFloat(), c.y + (r * 0.50f) * sin(hAng).toFloat()),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accent,
                            start = c,
                            end = Offset(c.x + (r * 0.72f) * cos(mAng).toFloat(), c.y + (r * 0.72f) * sin(mAng).toFloat()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = accent, radius = 3.dp.toPx(), center = c)
                    }
                    Text(timeFmt.format(now), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = textColor)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Schedule, null, tint = accent, modifier = Modifier.size(16.dp))
                            Text(city, style = MaterialTheme.typography.labelLarge, color = accent)
                        }
                        Text(timeFmt.format(now), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = textColor)
                        Text(dateFmt.format(now), style = MaterialTheme.typography.labelSmall, color = secondaryColor, maxLines = 1)
                    }
                    Canvas(modifier = Modifier.size(72.dp)) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(color = textColor.copy(alpha = 0.08f), radius = r)
                        drawCircle(color = accent.copy(alpha = 0.45f), radius = r, style = Stroke(width = 2.dp.toPx()))
                        val hour = (cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f)
                        val minute = cal.get(Calendar.MINUTE).toFloat()
                        val hAng = (hour * 30f - 90f) * (PI / 180f)
                        val mAng = (minute * 6f - 90f) * (PI / 180f)
                        drawLine(textColor, c, Offset(c.x + (r * 0.50f) * cos(hAng).toFloat(), c.y + (r * 0.50f) * sin(hAng).toFloat()), 3.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, c, Offset(c.x + (r * 0.74f) * cos(mAng).toFloat(), c.y + (r * 0.74f) * sin(mAng).toFloat()), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModularBatteryContent(
    widget: CustomPhotoWidget,
    telemetry: DeviceTelemetry,
    accent: Color,
    textColor: Color,
    secondaryColor: Color
) {
    if (widget.sizeSpan.spanRows == 1) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.BatteryChargingFull, null, tint = accent, modifier = Modifier.size(18.dp))
                Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = textColor)
            }
            if (widget.sizeSpan.spanCols > 1) {
                Text(telemetry.networkLabel, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
            }
        }
        return
    }
    val label = widget.customTitle.ifBlank { "Device Power" }
    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.BatteryChargingFull, null, tint = accent, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = secondaryColor, maxLines = 1)
            }
            Text(telemetry.networkLabel, style = MaterialTheme.typography.labelSmall, color = accent)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = textColor)
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 4.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(textColor.copy(alpha = 0.2f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    drawArc(accent, -90f, (telemetry.batteryPercent / 100f) * 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val storageRatio = (telemetry.storageUsedGb / telemetry.storageTotalGb.coerceAtLeast(1f)).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { storageRatio },
                color = accent,
                trackColor = textColor.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
            )
            Text(
                text = String.format(Locale.US, "%.0f/%.0f GB • %s", telemetry.storageUsedGb, telemetry.storageTotalGb, if (telemetry.isCharging) "Charging" else "Ready"),
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ModularChecklistContent(
    widget: CustomPhotoWidget,
    accent: Color,
    textColor: Color,
    secondaryColor: Color,
    onToggleLine: (String) -> Unit
) {
    val title = widget.customTitle.ifBlank { "Today's Tasks" }
    val rawLines = remember(widget.customSubtitle) {
        widget.customSubtitle.split(";;").map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("[ ] Morning focus", "[ ] Check calendar", "[x] Customize Aether") }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1
        )
        val maxShow = if (widget.sizeSpan == WidgetSizeSpan.FEATURED_2X2) 5 else 3
        rawLines.take(maxShow).forEachIndexed { idx, line ->
            val checked = line.startsWith("[x]", ignoreCase = true)
            val label = line.removePrefix("[x]").removePrefix("[X]").removePrefix("[ ]").trim()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val updated = rawLines.toMutableList()
                        updated[idx] = if (checked) "[ ] $label" else "[x] $label"
                        onToggleLine(updated.joinToString(";;"))
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = if (checked) "Completed" else "Incomplete",
                    tint = if (checked) accent else secondaryColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (checked) secondaryColor else textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ModularCountdownContent(
    widget: CustomPhotoWidget,
    accent: Color,
    textColor: Color,
    secondaryColor: Color
) {
    val eventTitle = widget.customTitle.ifBlank { "Special Day" }
    val dateStr = widget.customSubtitle.ifBlank { "2026-12-31" }
    val daysRemaining = remember(dateStr) {
        runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val target = fmt.parse(dateStr.trim()) ?: return@runCatching 32L
            val diff = target.time - System.currentTimeMillis()
            TimeUnit.MILLISECONDS.toDays(diff).coerceAtLeast(0L)
        }.getOrDefault(30L)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Event, null, tint = accent, modifier = Modifier.size(16.dp))
            Text(eventTitle, style = MaterialTheme.typography.labelLarge, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(daysRemaining.toString(), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = textColor)
            Text(if (daysRemaining == 1L) "day left" else "days left", style = MaterialTheme.typography.labelMedium, color = secondaryColor, modifier = Modifier.padding(bottom = 6.dp))
        }
        Text(dateStr, style = MaterialTheme.typography.labelSmall, color = secondaryColor)
    }
}

@Composable
private fun ModularQuoteContent(
    widget: CustomPhotoWidget,
    accent: Color,
    textColor: Color,
    secondaryColor: Color
) {
    val quote = widget.caption.ifBlank { widget.customTitle.ifBlank { "Create with clarity, live with calm." } }
    val author = widget.customSubtitle.ifBlank { "Daily Reflection" }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(Icons.Rounded.FormatQuote, null, tint = accent, modifier = Modifier.size(20.dp))
        Text(
            text = quote,
            fontFamily = PlayfairDisplayFamily,
            fontStyle = FontStyle.Italic,
            fontSize = if (widget.sizeSpan.spanCols <= 2) 13.sp else 16.sp,
            lineHeight = 20.sp,
            color = textColor,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
        Text(author, style = MaterialTheme.typography.labelSmall, color = secondaryColor, maxLines = 1)
    }
}

@Composable
private fun ModularMoonContent(
    widget: CustomPhotoWidget,
    accent: Color,
    textColor: Color,
    secondaryColor: Color
) {
    val (phaseName, ageDays, illuminationPct) = remember {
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
        Triple(name, age.toFloat(), illum)
    }
    val locationLabel = widget.customTitle.ifBlank { "Lunar Ephemeris" }

    Row(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(modifier = Modifier.size(46.dp)) {
            drawCircle(color = Color(0xFF13151B))
            drawCircle(color = textColor.copy(alpha = 0.25f), style = Stroke(width = 1.dp.toPx()))
            drawArc(
                color = Color(0xFFEBD9B4),
                startAngle = -90f,
                sweepAngle = 180f * (illuminationPct / 100f).coerceIn(0.08f, 1f),
                useCenter = true
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(phaseName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = textColor, maxLines = 1)
            Text(String.format(Locale.US, "%.1f d • %d%% illum", ageDays, illuminationPct), style = MaterialTheme.typography.labelSmall, color = secondaryColor)
            Text(locationLabel, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun ModularMediaContent(
    widget: CustomPhotoWidget,
    liveActivity: LiveSystemActivity,
    timerState: FocusTimerState,
    accent: Color,
    textColor: Color,
    secondaryColor: Color,
    onToggleMediaPlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit
) {
    val isPlaying = liveActivity.isMusicPlaying || timerState.mediaPlaying
    val title = liveActivity.musicTitle.ifBlank { widget.customTitle.ifBlank { timerState.trackTitle } }
    val artist = liveActivity.musicArtist.ifBlank { widget.customSubtitle.ifBlank { timerState.trackArtist } }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MusicNote, null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.labelSmall, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onSkipPrevious, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = textColor)
            }
            Surface(
                onClick = onToggleMediaPlay,
                shape = CircleShape,
                color = accent.copy(alpha = 0.25f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play Pause", tint = textColor)
                }
            }
            IconButton(onClick = onSkipNext, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = textColor)
            }
        }
    }
}
