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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.model.LiveSystemActivity
import kotlinx.coroutines.delay

@Composable
fun DynamicIslandPill(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    liveActivity: LiveSystemActivity,
    timerState: FocusTimerState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectFocus: (FocusMode) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMedia: () -> Unit,
    onSkipMedia: () -> Unit,
    onPreviousMedia: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor by animateColorAsState(
        targetValue = when {
            liveActivity.isCallActive -> Color(0xFF22C55E)
            else -> MaterialTheme.colorScheme.primary
        },
        label = "islandAccent"
    )

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(liveActivity.isCallActive) {
        if (liveActivity.isCallActive) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val cornerShape = RoundedCornerShape(if (isExpanded) 30.dp else 999.dp)

    Box(
        modifier = modifier
            .widthIn(min = 128.dp, max = 420.dp)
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
                        Color(0xF5070A12),
                        Color(0xEE0D1322)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isExpanded) 0.34f else 0.22f),
                        accentColor.copy(alpha = if (liveActivity.isCallActive || liveActivity.isMusicPlaying) 0.65f else 0.32f),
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
                    liveActivity = liveActivity,
                    timerState = timerState,
                    nowMs = nowMs,
                    accentColor = accentColor
                )
            } else {
                ExpandedIslandContent(
                    config = config,
                    telemetry = telemetry,
                    liveActivity = liveActivity,
                    timerState = timerState,
                    nowMs = nowMs,
                    accentColor = accentColor,
                    onSelectFocus = onSelectFocus,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                    onToggleMedia = onToggleMedia,
                    onSkipMedia = onSkipMedia,
                    onPreviousMedia = onPreviousMedia,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onOpenStudio = onOpenStudio
                )
            }
        }
    }
}

@Composable
private fun CompactIslandContent(
    config: LauncherConfig,
    liveActivity: LiveSystemActivity,
    timerState: FocusTimerState,
    nowMs: Long,
    accentColor: Color
) {
    val isMusicLive = liveActivity.isMusicPlaying || timerState.mediaPlaying
    val effectiveTrackTitle = when {
        liveActivity.isMusicPlaying && liveActivity.musicTitle.isNotBlank() -> liveActivity.musicTitle
        liveActivity.hasActiveMediaSession && liveActivity.musicTitle.isNotBlank() -> liveActivity.musicTitle
        timerState.mediaPlaying -> timerState.trackTitle
        else -> ""
    }

    when {
        liveActivity.isCallActive -> {
            val elapsedSecs = if (liveActivity.callStartedAtMs > 0L) {
                ((nowMs - liveActivity.callStartedAtMs) / 1000L).coerceAtLeast(0L)
            } else 0L
            val mm = elapsedSecs / 60
            val ss = elapsedSecs % 60
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E).copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Active Call",
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = liveActivity.callLabel.ifBlank { "Active Call" },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp)
                )
                Text(
                    text = String.format("%02d:%02d", mm, ss),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF4ADE80)
                )
                MiniEqualizer(color = Color(0xFF4ADE80))
            }
        }

        isMusicLive -> {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Music Playing",
                        tint = accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = effectiveTrackTitle.ifBlank { "Now Playing" },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 150.dp)
                )
                MiniEqualizer(color = accentColor)
            }
        }

        timerState.isRunning -> {
            val mins = timerState.remainingSeconds / 60
            val secs = timerState.remainingSeconds % 60
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
                Text(
                    text = "Focus",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        else -> {
            // Sleek minimal always-on iOS + Orion Island capsule (zero duplicate time/battery clutter)
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = config.activeFocusMode.title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.9f)
                )
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun ExpandedIslandContent(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    liveActivity: LiveSystemActivity,
    timerState: FocusTimerState,
    nowMs: Long,
    accentColor: Color,
    onSelectFocus: (FocusMode) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMedia: () -> Unit,
    onSkipMedia: () -> Unit,
    onPreviousMedia: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val isRealOrLocalPlaying = liveActivity.isMusicPlaying || timerState.mediaPlaying
    val displayTitle = when {
        liveActivity.musicTitle.isNotBlank() -> liveActivity.musicTitle
        liveActivity.isMusicPlaying -> "Music Playing"
        else -> timerState.trackTitle
    }
    val displayArtist = when {
        liveActivity.musicArtist.isNotBlank() -> liveActivity.musicArtist
        liveActivity.isMusicPlaying -> "Active Media Session"
        else -> timerState.trackArtist
    }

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
                    imageVector = if (liveActivity.isCallActive) Icons.Rounded.Call else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (liveActivity.isCallActive) "Ongoing Call" else "Live Activity",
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

        // Live Call Banner when on a call
        if (liveActivity.isCallActive) {
            val elapsedSecs = if (liveActivity.callStartedAtMs > 0L) {
                ((nowMs - liveActivity.callStartedAtMs) / 1000L).coerceAtLeast(0L)
            } else 0L
            val mm = elapsedSecs / 60
            val ss = elapsedSecs % 60
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF14532D).copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF22C55E).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Call, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(
                                text = liveActivity.callLabel.ifBlank { "Active Call" },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Connected • ${String.format("%02d:%02d", mm, ss)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF86EFAC)
                            )
                        }
                    }
                    MiniEqualizer(color = Color(0xFF4ADE80))
                }
            }
        }

        // Live Media Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRealOrLocalPlaying) {
                            MiniEqualizer(color = MaterialTheme.colorScheme.primary)
                        } else {
                            Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayArtist,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(
                        onClick = onPreviousMedia,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.1f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", modifier = Modifier.size(17.dp))
                    }
                    FilledTonalIconButton(
                        onClick = onToggleMedia,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.size(32.dp).testTag("island_media_toggle")
                    ) {
                        Icon(
                            imageVector = if (isRealOrLocalPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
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
                        modifier = Modifier.size(32.dp).testTag("island_media_skip")
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        if (!liveActivity.hasNotificationAccess) {
            Surface(
                onClick = onOpenNotificationAccess,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Enable Notification Access for song titles & caller ID",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Focus Mode Quick Switcher + Timer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FocusMode.entries.forEach { mode ->
                val selected = mode == config.activeFocusMode
                Surface(
                    onClick = { onSelectFocus(mode) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    val mins = timerState.remainingSeconds / 60
                    val secs = timerState.remainingSeconds % 60
                    Text(
                        text = "Focus ${String.format("%02d:%02d", mins, secs)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = "• ${telemetry.networkLabel} ${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(
                        onClick = onToggleTimer,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.size(30.dp).testTag("island_timer_toggle")
                    ) {
                        Icon(
                            imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Toggle focus timer",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onResetTimer,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.1f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.size(30.dp).testTag("island_timer_reset")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", modifier = Modifier.size(15.dp))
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
