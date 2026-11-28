package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DeviceTelemetry
import com.example.model.FocusMode
import com.example.model.FocusTimerState
import com.example.model.LauncherConfig

@Composable
fun DynamicIslandPill(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    timerState: FocusTimerState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectFocus: (FocusMode) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMedia: () -> Unit,
    onSkipMedia: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        label = "islandAccent"
    )

    val cornerShape = RoundedCornerShape(if (isExpanded) 30.dp else 999.dp)

    Box(
        modifier = modifier
            .widthIn(max = 420.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clip(cornerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xEE080B14),
                        Color(0xE8101626)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isExpanded) 0.34f else 0.22f),
                        accentColor.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.14f)
                    )
                ),
                shape = cornerShape
            )
            .clickable { onToggleExpand() }
            .testTag("dynamic_island_pill")
    ) {
        AnimatedContent(
            targetState = isExpanded,
            label = "islandContent"
        ) { expanded ->
            if (!expanded) {
                CompactIslandContent(
                    config = config,
                    telemetry = telemetry,
                    timerState = timerState,
                    accentColor = accentColor
                )
            } else {
                ExpandedIslandContent(
                    config = config,
                    telemetry = telemetry,
                    timerState = timerState,
                    accentColor = accentColor,
                    onSelectFocus = onSelectFocus,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                    onToggleMedia = onToggleMedia,
                    onSkipMedia = onSkipMedia,
                    onOpenStudio = onOpenStudio
                )
            }
        }
    }
}

@Composable
private fun CompactIslandContent(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    timerState: FocusTimerState,
    accentColor: Color
) {
    Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accentColor)
        )

        if (timerState.isRunning) {
            val mins = timerState.remainingSeconds / 60
            val secs = timerState.remainingSeconds % 60
            Text(
                text = String.format("%02d:%02d", mins, secs),
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        } else {
            Text(
                text = config.activeFocusMode.title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }

        if (timerState.mediaPlaying) {
            MiniEqualizer(color = accentColor)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = "Battery",
                tint = if (telemetry.batteryPercent > 20) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${telemetry.batteryPercent}%",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun ExpandedIslandContent(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    timerState: FocusTimerState,
    accentColor: Color,
    onSelectFocus: (FocusMode) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMedia: () -> Unit,
    onSkipMedia: () -> Unit,
    onOpenStudio: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Live Activity • ${config.blendPreset.title}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
            Surface(
                onClick = onOpenStudio,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.testTag("island_studio_shortcut")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Customize",
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("Studio", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }

        // Focus Mode Quick Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FocusMode.entries.forEach { mode ->
                val selected = mode == config.activeFocusMode
                Surface(
                    onClick = { onSelectFocus(mode) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) accentColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) accentColor else Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Media + Focus Timer Twin Live Modules
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Focus Timer Pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Timer, null, tint = accentColor, modifier = Modifier.size(13.dp))
                            Text("Focus", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                        }
                        val mins = timerState.remainingSeconds / 60
                        val secs = timerState.remainingSeconds % 60
                        Text(
                            text = String.format("%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalIconButton(
                            onClick = onToggleTimer,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = accentColor.copy(alpha = 0.24f),
                                contentColor = accentColor
                            ),
                            modifier = Modifier.size(34.dp).testTag("island_timer_toggle")
                        ) {
                            Icon(
                                imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Toggle focus timer",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onResetTimer,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.1f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(34.dp).testTag("island_timer_reset")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Spatial Audio Pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.MusicNote, null, tint = accentColor, modifier = Modifier.size(13.dp))
                            Text(
                                text = timerState.trackTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${telemetry.networkLabel} • ${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalIconButton(
                            onClick = onToggleMedia,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = accentColor.copy(alpha = 0.24f),
                                contentColor = accentColor
                            ),
                            modifier = Modifier.size(34.dp).testTag("island_media_toggle")
                        ) {
                            Icon(
                                imageVector = if (timerState.mediaPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play pause media",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onSkipMedia,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.1f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(34.dp).testTag("island_media_skip")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Skip track", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniEqualizer(color: Color) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(300), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(430), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.height(14.dp)
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((12 * fraction).dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
