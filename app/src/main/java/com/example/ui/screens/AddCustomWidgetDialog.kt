package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ClockWidgetVariant
import com.example.model.CuratedArtwork
import com.example.model.CustomPhotoWidget
import com.example.model.DeviceTelemetry
import com.example.model.HomeLayoutPacker
import com.example.model.HomeWidgetType
import com.example.model.LauncherConfig
import com.example.model.PhotoWidgetFrameStyle
import com.example.model.WidgetSizeSpan
import com.example.model.WidgetSurfaceStyle
import com.example.ui.components.CustomPhotoWidgetCard
import com.example.ui.components.LiquidGlassSurface
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomWidgetDialog(
    config: LauncherConfig,
    telemetry: DeviceTelemetry = DeviceTelemetry(),
    existingWidget: CustomPhotoWidget?,
    defaultPageIndex: Int = 0,
    totalHomePages: Int = 1,
    onPersistWidgetImage: suspend (Uri) -> String?,
    onPickSystemWidget: (targetPageIndex: Int, sizeSpan: WidgetSizeSpan) -> Unit = { _, _ -> },
    onSaveWidget: (CustomPhotoWidget) -> Unit,
    onDeleteWidget: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var widgetType by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.widgetType ?: HomeWidgetType.PHOTO)
    }
    var imagePath by remember(existingWidget?.id) { mutableStateOf(existingWidget?.imagePath) }
    var selectedArtwork by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.curatedArtwork ?: config.selectedArtwork)
    }
    var surfaceStyle by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.surfaceStyle ?: WidgetSurfaceStyle.CLEAR_GLASS)
    }
    var sizeSpan by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.sizeSpan ?: WidgetSizeSpan.COMPACT_1X1)
    }
    var pageIndex by remember(existingWidget?.id, defaultPageIndex) {
        mutableIntStateOf(existingWidget?.pageIndex ?: defaultPageIndex.coerceAtLeast(0))
    }
    var orderIndex by remember(existingWidget?.id) {
        mutableIntStateOf(existingWidget?.orderIndex ?: 0)
    }
    var clockVariant by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.clockVariant ?: ClockWidgetVariant.STACKED_BOLD)
    }
    var caption by remember(existingWidget?.id) { mutableStateOf(existingWidget?.caption.orEmpty()) }
    var customTitle by remember(existingWidget?.id) { mutableStateOf(existingWidget?.customTitle.orEmpty()) }
    var customSubtitle by remember(existingWidget?.id) { mutableStateOf(existingWidget?.customSubtitle.orEmpty()) }
    var accentHex by remember(existingWidget?.id) { mutableStateOf(existingWidget?.accentHex) }
    var hueSlider by remember(existingWidget?.id) { mutableFloatStateOf(200f) }
    var isSavingImage by remember { mutableStateOf(false) }
    var imageLoadError by remember { mutableStateOf<String?>(null) }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            isSavingImage = true
            imageLoadError = null
            val persisted = onPersistWidgetImage(uri)
            if (persisted != null) {
                imagePath = persisted
            } else {
                imageLoadError = "Could not import selected image. Try 'Browse Files'."
            }
            isSavingImage = false
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    val fileImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedUri(uri) }

    val mappedFrame = when (surfaceStyle) {
        WidgetSurfaceStyle.GILDED_GOLD -> PhotoWidgetFrameStyle.GILDED_GOLD
        WidgetSurfaceStyle.SCALLOPED_FLOWER -> PhotoWidgetFrameStyle.SCALLOPED_FLOWER
        WidgetSurfaceStyle.CAPSULE_PILL -> PhotoWidgetFrameStyle.CAPSULE_PILL
        else -> PhotoWidgetFrameStyle.FROSTED_CARD
    }

    val previewWidget = remember(
        existingWidget?.id, widgetType, imagePath, selectedArtwork, mappedFrame, surfaceStyle, sizeSpan, caption, customTitle, customSubtitle, accentHex, pageIndex, orderIndex, clockVariant
    ) {
        CustomPhotoWidget(
            id = existingWidget?.id ?: java.util.UUID.randomUUID().toString(),
            widgetType = widgetType,
            imagePath = imagePath,
            curatedArtwork = selectedArtwork,
            frameStyle = mappedFrame,
            surfaceStyle = surfaceStyle,
            sizeSpan = sizeSpan,
            caption = caption.trim(),
            customTitle = customTitle.trim(),
            customSubtitle = customSubtitle.trim(),
            accentHex = accentHex,
            pageIndex = pageIndex,
            orderIndex = orderIndex,
            clockVariant = clockVariant
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD8050811))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(top = statusTop + 12.dp, bottom = navBottom + 12.dp, start = 16.dp, end = 16.dp)
            .testTag("add_custom_widget_dialog"),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(30.dp),
            glassIntensity = 0.88f,
            specularBorders = true,
            blendPreset = config.blendPreset,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume click */ }
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (existingWidget != null) "Customize Widget" else "iOS 26 Widget Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Add Calendar, Weather, Clock, Notes, Photos or Android Widgets",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("widget_dialog_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close widget creator", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    // Live Widget Preview
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewWidthFraction = when (sizeSpan) {
                                WidgetSizeSpan.MINI_1X1 -> 0.34f
                                WidgetSizeSpan.PILL_2X1 -> 0.56f
                                WidgetSizeSpan.COMPACT_1X1 -> 0.54f
                                WidgetSizeSpan.WIDE_4X1 -> 0.96f
                                WidgetSizeSpan.WIDE_2X1 -> 0.96f
                                WidgetSizeSpan.FEATURED_2X2 -> 0.92f
                            }
                            val previewHeight = HomeLayoutPacker.widgetHeightDp(previewWidget).coerceAtMost(200).dp
                            CustomPhotoWidgetCard(
                                widget = previewWidget,
                                isEditMode = false,
                                config = config,
                                telemetry = telemetry,
                                onClick = {},
                                onRemove = {},
                                modifier = Modifier
                                    .fillMaxWidth(previewWidthFraction)
                                    .height(previewHeight)
                            )
                        }
                    }

                    // Real Android AppWidgetHost option (when adding new)
                    if (existingWidget == null) {
                        item {
                            FilledTonalButton(
                                onClick = { onPickSystemWidget(pageIndex, sizeSpan) },
                                modifier = Modifier.fillMaxWidth().testTag("widget_pick_android_system")
                            ) {
                                Icon(Icons.Rounded.Android, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Add Installed Android App Widget (Google Calendar, Spotify, etc.)")
                            }
                        }
                    }

                    // Widget Category / Type Selection (10 built-in customizable types!)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Widget Type",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HomeWidgetType.entries.forEach { type ->
                                    FilterChip(
                                        selected = widgetType == type,
                                        onClick = {
                                            widgetType = type
                                            if (existingWidget == null && type == HomeWidgetType.CALENDAR && sizeSpan == WidgetSizeSpan.COMPACT_1X1) {
                                                sizeSpan = WidgetSizeSpan.WIDE_2X1
                                            }
                                        },
                                        label = { Text(type.title) },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("widget_type_chip_${type.name}")
                                    )
                                }
                            }
                        }
                    }

                    // Type-specific content customization
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Content & Data",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            when (widgetType) {
                                HomeWidgetType.PHOTO -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                runCatching {
                                                    imagePickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }.onFailure {
                                                    fileImagePickerLauncher.launch("image/*")
                                                }
                                            },
                                            enabled = !isSavingImage,
                                            modifier = Modifier.weight(1f).testTag("widget_pick_device_image")
                                        ) {
                                            Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(
                                                if (isSavingImage) "Loading..."
                                                else if (imagePath != null) "Change Photo"
                                                else "Choose Photo"
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { fileImagePickerLauncher.launch("image/*") },
                                            enabled = !isSavingImage,
                                            modifier = Modifier.testTag("widget_pick_file_image")
                                        ) {
                                            Text("Browse Files")
                                        }
                                        if (imagePath != null) {
                                            OutlinedButton(
                                                onClick = { imagePath = null },
                                                modifier = Modifier.testTag("widget_clear_custom_photo")
                                            ) {
                                                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    if (imageLoadError != null) {
                                        Text(
                                            text = imageLoadError.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CuratedArtwork.entries.forEach { art ->
                                            FilterChip(
                                                selected = imagePath == null && selectedArtwork == art,
                                                onClick = {
                                                    imagePath = null
                                                    selectedArtwork = art
                                                },
                                                label = { Text(art.title) },
                                                shape = CircleShape,
                                                modifier = Modifier.testTag("widget_art_chip_${art.name}")
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = caption,
                                        onValueChange = { caption = it },
                                        label = { Text("Optional Caption") },
                                        placeholder = { Text("e.g. Summer Memories, Gallery Piece") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth().testTag("widget_caption_input")
                                    )
                                }
                                HomeWidgetType.CALENDAR -> {
                                    OutlinedTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        label = { Text("Header Label (Optional)") },
                                        placeholder = { Text("e.g. Work Schedule, Personal") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = customSubtitle,
                                        onValueChange = { customSubtitle = it },
                                        label = { Text("Today's Agenda / Event Note") },
                                        placeholder = { Text("e.g. Design Review at 3 PM") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                HomeWidgetType.WEATHER -> {
                                    OutlinedTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        label = { Text("City Name") },
                                        placeholder = { Text("e.g. San Francisco, Tokyo") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = customSubtitle,
                                        onValueChange = { customSubtitle = it },
                                        label = { Text("Condition & Temp") },
                                        placeholder = { Text("e.g. Sunny • 22°C") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                HomeWidgetType.CLOCK -> {
                                    Text(
                                        text = "Clock Style",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ClockWidgetVariant.entries.forEach { variant ->
                                            FilterChip(
                                                selected = clockVariant == variant,
                                                onClick = { clockVariant = variant },
                                                label = { Text(variant.title) },
                                                shape = CircleShape,
                                                modifier = Modifier.testTag("widget_clock_variant_${variant.name}")
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        label = { Text("City / Clock Label") },
                                        placeholder = { Text("e.g. Local Time, London, Tokyo") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = customSubtitle,
                                        onValueChange = { customSubtitle = it },
                                        label = { Text("UTC Offset Hours (Optional)") },
                                        placeholder = { Text("e.g. 0, +9, -5") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                HomeWidgetType.NOTES -> {
                                    OutlinedTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        label = { Text("Checklist Title") },
                                        placeholder = { Text("e.g. Daily Goals, Groceries") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = customSubtitle,
                                        onValueChange = { customSubtitle = it },
                                        label = { Text("Items (separate with ;;)") },
                                        placeholder = { Text("[ ] Morning walk;;[ ] Read 20 pages;;[x] Setup Aether") },
                                        maxLines = 3,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                HomeWidgetType.COUNTDOWN -> {
                                    OutlinedTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        label = { Text("Event Name") },
                                        placeholder = { Text("e.g. Summer Trip, Birthday") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = customSubtitle,
                                        onValueChange = { customSubtitle = it },
                                        label = { Text("Target Date (YYYY-MM-DD)") },
                                        placeholder = { Text("2026-12-31") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                HomeWidgetType.QUOTE -> {
                                    OutlinedTextField(
                                        value = caption,
                                        onValueChange = { caption = it },
                                        label = { Text("Quote or Mantra") },
                                        placeholder = { Text("Create with clarity, live with calm.") },
                                        maxLines = 2,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = customSubtitle,
                                        onValueChange = { customSubtitle = it },
                                        label = { Text("Author / Subtitle") },
                                        placeholder = { Text("Daily Reflection") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                else -> {
                                    OutlinedTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        label = { Text("Custom Title (Optional)") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (widgetType != HomeWidgetType.PHOTO) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                imagePickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }.onFailure {
                                                fileImagePickerLauncher.launch("image/*")
                                            }
                                        },
                                        enabled = !isSavingImage,
                                        modifier = Modifier.weight(1f).testTag("widget_optional_bg_image")
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(if (imagePath != null) "Change Background Photo" else "Background Photo (Optional)")
                                    }
                                    OutlinedButton(
                                        onClick = { fileImagePickerLauncher.launch("image/*") },
                                        enabled = !isSavingImage
                                    ) {
                                        Text("Files")
                                    }
                                    if (imagePath != null) {
                                        TextButton(onClick = { imagePath = null }) {
                                            Text("Clear", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Surface Style / Skin
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Widget Surface Style",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WidgetSurfaceStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = surfaceStyle == style,
                                        onClick = { surfaceStyle = style },
                                        label = { Text(style.title) },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("widget_surface_chip_${style.name}")
                                    )
                                }
                            }
                        }
                    }

                    // Per-widget Custom Tint Color
                    if (widgetType != HomeWidgetType.PHOTO) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Widget Accent Tint",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (accentHex != null) {
                                        TextButton(onClick = { accentHex = null }) {
                                            Text("Match Theme", color = Color.White.copy(alpha = 0.78f))
                                        }
                                    }
                                }
                                val presets = listOf(
                                    0xFF38BDF8L, 0xFFF59E0BL, 0xFFF43F5EL, 0xFF34D399L,
                                    0xFFA78BFAL, 0xFFE5C17FL, 0xFFFFFFFFL
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    presets.forEach { hex ->
                                        val selected = accentHex == hex
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                                    shape = CircleShape
                                                )
                                                .clickable { accentHex = hex }
                                        )
                                    }
                                }
                                Slider(
                                    value = hueSlider,
                                    onValueChange = { h ->
                                        hueSlider = h
                                        accentHex = Color.hsl(h, 0.78f, 0.62f).toArgb().toLong() and 0xFFFFFFFFL
                                    },
                                    valueRange = 0f..360f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = accentHex?.let { Color(it) } ?: Color.White,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                                    )
                                )
                            }
                        }
                    }

                    // Size Span
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Widget Size",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WidgetSizeSpan.entries.forEach { span ->
                                    FilterChip(
                                        selected = sizeSpan == span,
                                        onClick = { sizeSpan = span },
                                        label = { Text(span.title) },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("widget_size_chip_${span.name}")
                                    )
                                }
                            }
                        }
                    }

                    // Grid Position (Order on page)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Grid Position (Order #$orderIndex)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { orderIndex = (orderIndex - 1).coerceAtLeast(0) },
                                    modifier = Modifier.testTag("widget_order_minus")
                                ) {
                                    Text("← Earlier")
                                }
                                OutlinedButton(
                                    onClick = { orderIndex = (orderIndex + 1).coerceAtMost(40) },
                                    modifier = Modifier.testTag("widget_order_plus")
                                ) {
                                    Text("Later →")
                                }
                                if (orderIndex != 0) {
                                    TextButton(onClick = { orderIndex = 0 }) {
                                        Text("Top (0)")
                                    }
                                }
                            }
                        }
                    }

                    // Target Home Page
                    item {
                        val pageCountChoices = maxOf(totalHomePages, pageIndex + 1).coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Home Page Placement",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (idx in 0 until pageCountChoices) {
                                    FilterChip(
                                        selected = pageIndex == idx,
                                        onClick = { pageIndex = idx },
                                        label = { Text("Page ${idx + 1}") },
                                        shape = CircleShape
                                    )
                                }
                                FilterChip(
                                    selected = pageIndex == pageCountChoices,
                                    onClick = { pageIndex = pageCountChoices },
                                    label = { Text("+ New Page ${pageCountChoices + 1}") },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("widget_new_page_chip")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (existingWidget != null) {
                        TextButton(
                            onClick = { onDeleteWidget(existingWidget.id) },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("widget_dialog_delete")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Remove")
                        }
                    } else {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = Color.White.copy(alpha = 0.75f))
                        }
                    }

                    Button(
                        onClick = { onSaveWidget(previewWidget) },
                        enabled = !isSavingImage,
                        modifier = Modifier.testTag("widget_dialog_save")
                    ) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (existingWidget != null) "Save Widget" else "Add to Page ${pageIndex + 1}")
                    }
                }
            }
        }
    }
}
