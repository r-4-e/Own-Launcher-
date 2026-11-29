package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CuratedArtwork
import com.example.model.CustomPhotoWidget
import com.example.model.LauncherConfig
import com.example.model.PhotoWidgetFrameStyle
import com.example.model.WidgetSizeSpan
import com.example.ui.components.CustomPhotoWidgetCard
import com.example.ui.components.LiquidGlassSurface
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomWidgetDialog(
    config: LauncherConfig,
    existingWidget: CustomPhotoWidget?,
    defaultPageIndex: Int = 0,
    totalHomePages: Int = 1,
    onPersistWidgetImage: suspend (Uri) -> String?,
    onSaveWidget: (
        existingId: String?,
        imagePath: String?,
        curatedArtwork: CuratedArtwork,
        frameStyle: PhotoWidgetFrameStyle,
        sizeSpan: WidgetSizeSpan,
        caption: String,
        pageIndex: Int
    ) -> Unit,
    onDeleteWidget: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var imagePath by remember(existingWidget?.id) { mutableStateOf(existingWidget?.imagePath) }
    var selectedArtwork by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.curatedArtwork ?: config.selectedArtwork)
    }
    var frameStyle by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.frameStyle ?: config.photoWidgetFrameStyle)
    }
    var sizeSpan by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.sizeSpan ?: WidgetSizeSpan.COMPACT_1X1)
    }
    var pageIndex by remember(existingWidget?.id, defaultPageIndex) {
        mutableStateOf(existingWidget?.pageIndex ?: defaultPageIndex.coerceAtLeast(0))
    }
    var caption by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.caption.orEmpty())
    }
    var isSavingImage by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isSavingImage = true
                val persisted = onPersistWidgetImage(uri)
                if (persisted != null) {
                    imagePath = persisted
                }
                isSavingImage = false
            }
        }
    }

    val previewWidget = remember(existingWidget?.id, imagePath, selectedArtwork, frameStyle, sizeSpan, caption, pageIndex) {
        CustomPhotoWidget(
            id = existingWidget?.id ?: "preview",
            imagePath = imagePath,
            curatedArtwork = selectedArtwork,
            frameStyle = frameStyle,
            sizeSpan = sizeSpan,
            caption = caption,
            pageIndex = pageIndex
        )
    }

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
            glassIntensity = 0.85f,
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
                    Column {
                        Text(
                            text = if (existingWidget != null) "Edit Image Widget" else "New Custom Image Widget",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Pick a photo from your phone or curated gallery",
                            style = MaterialTheme.typography.bodyMedium,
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

                Spacer(modifier = Modifier.height(12.dp))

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
                                WidgetSizeSpan.COMPACT_1X1 -> 0.50f
                                WidgetSizeSpan.WIDE_2X1 -> 0.96f
                                WidgetSizeSpan.FEATURED_2X2 -> 0.86f
                            }
                            val previewHeight = when (sizeSpan) {
                                WidgetSizeSpan.COMPACT_1X1 -> 150.dp
                                WidgetSizeSpan.WIDE_2X1 -> 124.dp
                                WidgetSizeSpan.FEATURED_2X2 -> 196.dp
                            }
                            CustomPhotoWidgetCard(
                                widget = previewWidget,
                                isEditMode = false,
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemove = {},
                                modifier = Modifier
                                    .fillMaxWidth(previewWidthFraction)
                                    .height(previewHeight)
                            )
                        }
                    }

                    // Pick photo from device
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isSavingImage,
                                modifier = Modifier.weight(1f).testTag("widget_pick_device_image")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    if (isSavingImage) "Loading Photo..."
                                    else if (imagePath != null) "Change Phone Photo"
                                    else "Choose Photo from Phone"
                                )
                            }
                            if (imagePath != null) {
                                OutlinedButton(
                                    onClick = { imagePath = null },
                                    modifier = Modifier.testTag("widget_clear_custom_photo")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Use Art")
                                }
                            }
                        }
                    }

                    // Curated Gallery Fallback Selection
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Or Select Curated Artwork",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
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
                        }
                    }

                    // Frame Geometry
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Frame Style",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PhotoWidgetFrameStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = frameStyle == style,
                                        onClick = { frameStyle = style },
                                        label = { Text(style.title) },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("widget_frame_chip_${style.name}")
                                    )
                                }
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

                    // Optional Caption
                    item {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            label = { Text("Optional Caption") },
                            placeholder = { Text("e.g. Summer Memories, Gallery Piece") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("widget_caption_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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
                        onClick = {
                            onSaveWidget(
                                existingWidget?.id,
                                imagePath,
                                selectedArtwork,
                                frameStyle,
                                sizeSpan,
                                caption,
                                pageIndex
                            )
                        },
                        enabled = !isSavingImage,
                        modifier = Modifier.testTag("widget_dialog_save")
                    ) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (existingWidget != null) "Save Changes" else "Add to Page ${pageIndex + 1}")
                    }
                }
            }
        }
    }
}
