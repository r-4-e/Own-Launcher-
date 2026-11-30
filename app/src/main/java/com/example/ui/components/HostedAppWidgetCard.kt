package com.example.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.HostedAppWidget
import com.example.model.LauncherConfig

@Composable
fun HostedAppWidgetCard(
    hosted: HostedAppWidget,
    appWidgetHost: AppWidgetHost?,
    config: LauncherConfig,
    isEditMode: Boolean,
    onRemove: () -> Unit,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val providerInfo = remember(hosted.appWidgetId) {
        runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetInfo(hosted.appWidgetId)
        }.getOrNull()
    }

    LiquidGlassSurface(
        shape = RoundedCornerShape(config.glassCornerRadiusDp.coerceIn(14f, 34f).dp),
        glassIntensity = config.glassIntensity,
        specularBorders = config.specularBorders,
        blendPreset = config.blendPreset,
        modifier = modifier.testTag("hosted_app_widget_${hosted.appWidgetId}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (appWidgetHost != null && providerInfo != null) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            runCatching {
                                val hostView = appWidgetHost.createView(ctx, hosted.appWidgetId, providerInfo)
                                hostView.setAppWidget(hosted.appWidgetId, providerInfo)
                                addView(
                                    hostView,
                                    FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT,
                                        FrameLayout.LayoutParams.MATCH_PARENT
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize().padding(4.dp)
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "${hosted.label} (Unavailable)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }

            if (isEditMode) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (onMoveEarlier != null) {
                        Surface(
                            onClick = onMoveEarlier,
                            shape = CircleShape,
                            color = Color(0xCC111827),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move earlier", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (onMoveLater != null) {
                        Surface(
                            onClick = onMoveLater,
                            shape = CircleShape,
                            color = Color(0xCC111827),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move later", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Surface(
                        onClick = onRemove,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("remove_hosted_widget_${hosted.appWidgetId}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove system widget",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
