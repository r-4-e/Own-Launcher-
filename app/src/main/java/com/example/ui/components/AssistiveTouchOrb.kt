package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.LauncherConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AssistiveTouchOrb(
    config: LauncherConfig,
    onOpenControlCenter: () -> Unit,
    onGoHome: () -> Unit,
    onCreateWidgetPage: () -> Unit,
    onToggleDynamicIsland: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val orbSizePx = with(density) { 54.dp.toPx() }
        val edgePadPx = with(density) { 12.dp.toPx() }
        val topMinPx = with(density) { 92.dp.toPx() }
        val bottomMaxPx = (maxH - with(density) { 130.dp.toPx() }).coerceAtLeast(topMinPx + 100f)

        var initialized by remember { mutableStateOf(false) }
        var targetX by remember { mutableFloatStateOf(0f) }
        var targetY by remember { mutableFloatStateOf(0f) }

        if (!initialized && maxW > 0f && maxH > 0f) {
            targetX = maxW - orbSizePx - edgePadPx
            targetY = (maxH * 0.56f).coerceIn(topMinPx, bottomMaxPx)
            initialized = true
        }

        val animX by animateFloatAsState(
            targetValue = targetX,
            animationSpec = spring(stiffness = 460f, dampingRatio = 0.78f),
            label = "assistiveOrbX"
        )
        val animY by animateFloatAsState(
            targetValue = targetY,
            animationSpec = spring(stiffness = 460f, dampingRatio = 0.78f),
            label = "assistiveOrbY"
        )
        val idleAlpha by animateFloatAsState(
            targetValue = if (isDragging || isMenuOpen) 1f else 0.72f,
            label = "assistiveOrbAlpha"
        )

        AnimatedVisibility(
            visible = isMenuOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isMenuOpen = false }
            )
        }

        AnimatedVisibility(
            visible = isMenuOpen,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(32.dp),
                glassIntensity = 0.88f,
                specularBorders = true,
                blendPreset = config.blendPreset,
                modifier = Modifier
                    .padding(24.dp)
                    .size(width = 296.dp, height = 252.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .testTag("assistive_touch_menu")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "AssistiveTouch",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AssistiveMenuTile(
                            icon = Icons.Rounded.Tune,
                            label = "Control\nCenter",
                            highlight = true,
                            onClick = {
                                isMenuOpen = false
                                onOpenControlCenter()
                            }
                        )
                        AssistiveMenuTile(
                            icon = Icons.Rounded.Home,
                            label = "Home\nScreen",
                            onClick = {
                                isMenuOpen = false
                                onGoHome()
                            }
                        )
                        AssistiveMenuTile(
                            icon = Icons.Rounded.AddToHomeScreen,
                            label = "New\nWidget Page",
                            onClick = {
                                isMenuOpen = false
                                onCreateWidgetPage()
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AssistiveMenuTile(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "Dynamic\nIsland",
                            onClick = {
                                isMenuOpen = false
                                onToggleDynamicIsland()
                            }
                        )
                        AssistiveMenuTile(
                            icon = Icons.Rounded.Lock,
                            label = "Lock\nScreen",
                            onClick = {
                                isMenuOpen = false
                                onOpenLockScreen()
                            }
                        )
                        AssistiveMenuTile(
                            icon = Icons.Rounded.DashboardCustomize,
                            label = "Aether\nHub",
                            onClick = {
                                isMenuOpen = false
                                onOpenStudio()
                            }
                        )
                    }
                }
            }
        }

        // Draggable iOS AssistiveTouch Concentric Floating Orb
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (if (isDragging) targetX else animX).roundToInt(),
                        y = (if (isDragging) targetY else animY).roundToInt()
                    )
                }
                .size(54.dp)
                .alpha(idleAlpha)
                .clip(RoundedCornerShape(17.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xD61A2234),
                            Color(0xDF0B0F1A)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    shape = RoundedCornerShape(17.dp)
                )
                .pointerInput(maxW, maxH) {
                    detectDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = {
                            isDragging = false
                            val centerX = targetX + orbSizePx / 2f
                            targetX = if (centerX < maxW / 2f) {
                                edgePadPx
                            } else {
                                (maxW - orbSizePx - edgePadPx).coerceAtLeast(edgePadPx)
                            }
                        },
                        onDragCancel = { isDragging = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            targetX = (targetX + dragAmount.x).coerceIn(edgePadPx, (maxW - orbSizePx - edgePadPx).coerceAtLeast(edgePadPx))
                            targetY = (targetY + dragAmount.y).coerceIn(topMinPx, bottomMaxPx)
                        }
                    )
                }
                .combinedClickable(
                    onClick = { isMenuOpen = !isMenuOpen },
                    onDoubleClick = {
                        isMenuOpen = false
                        onOpenControlCenter()
                    }
                )
                .testTag("assistive_touch_orb"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.90f))
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistiveMenuTile(
    icon: ImageVector,
    label: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (highlight) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.16f),
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label.replace("\n", " "),
                    tint = if (highlight) MaterialTheme.colorScheme.onPrimary else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.92f),
            textAlign = TextAlign.Center,
            lineHeight = MaterialTheme.typography.labelSmall.lineHeight
        )
    }
}
