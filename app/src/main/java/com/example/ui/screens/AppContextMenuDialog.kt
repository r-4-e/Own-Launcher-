package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AppEntry
import com.example.model.LauncherConfig
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.resolveIconShape

@Composable
fun AppContextMenuDialog(
    app: AppEntry,
    iconBitmap: ImageBitmap?,
    config: LauncherConfig,
    onTogglePinHome: () -> Unit,
    onToggleDock: () -> Unit,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    val isPinned = app.packageName in config.pinnedHomePackages
    val isDocked = app.packageName in config.dockPackages

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            glassIntensity = 0.85f,
            specularBorders = true,
            blendPreset = config.blendPreset,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_context_menu")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    val shape = resolveIconShape(config.iconShape)
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = app.displayName,
                            modifier = Modifier.size(46.dp).clip(shape)
                        )
                    } else {
                        Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                    Column {
                        Text(app.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(app.category.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }

                ContextMenuRow(
                    icon = Icons.Rounded.PushPin,
                    label = if (isPinned) "Unpin from Home" else "Pin to Home",
                    onClick = onTogglePinHome,
                    testTag = "context_pin_home"
                )
                ContextMenuRow(
                    icon = Icons.Rounded.Dock,
                    label = if (isDocked) "Remove from Dock" else "Add to Dock",
                    onClick = onToggleDock,
                    testTag = "context_toggle_dock"
                )
                ContextMenuRow(
                    icon = Icons.Rounded.Edit,
                    label = "Rename App Label",
                    onClick = onRename,
                    testTag = "context_rename_app"
                )
                ContextMenuRow(
                    icon = Icons.Rounded.Info,
                    label = "App Info & Storage",
                    onClick = onAppInfo,
                    testTag = "context_app_info"
                )
                ContextMenuRow(
                    icon = Icons.Rounded.VisibilityOff,
                    label = "Hide from Launcher",
                    tint = MaterialTheme.colorScheme.tertiary,
                    onClick = onHide,
                    testTag = "context_hide_app"
                )
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
        }
    }
}

@Composable
fun RenameAppDialog(
    app: AppEntry,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(app.packageName) { mutableStateOf(app.displayName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename ${app.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Leave empty to restore the original system name.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Custom Label") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
