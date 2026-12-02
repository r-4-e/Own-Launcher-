package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.model.HomeFolder
import com.example.model.LauncherConfig
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.resolveIconShape
import com.example.ui.theme.ObsidianSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppContextMenuDialog(
    app: AppEntry,
    iconBitmap: ImageBitmap?,
    config: LauncherConfig,
    folders: List<HomeFolder> = config.homeFolders,
    containingFolder: HomeFolder? = folders.find { app.packageName in it.packages },
    onTogglePinHome: () -> Unit,
    onToggleDock: () -> Unit,
    onAddToFolder: (String) -> Unit = {},
    onCreateFolderWithApp: () -> Unit = {},
    onRemoveFromFolder: (String) -> Unit = {},
    onRename: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    val isPinned = app.packageName in config.pinnedHomePackages
    val isDocked = app.packageName in config.dockPackages
    var showFolderPicker by remember(app.packageName) { mutableStateOf(false) }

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
                    val shape = resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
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
                        Text(
                            text = containingFolder?.let { "${app.category.title} • In ${it.name}" } ?: app.category.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                ContextMenuRow(
                    icon = Icons.Rounded.Folder,
                    label = if (showFolderPicker) "Choose Destination Folder…" else "Add to Folder",
                    onClick = { showFolderPicker = !showFolderPicker },
                    testTag = "context_add_to_folder"
                )

                AnimatedVisibility(visible = showFolderPicker) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        folders.forEach { folder ->
                            val alreadyInside = folder.id == containingFolder?.id
                            AssistChip(
                                onClick = { onAddToFolder(folder.id) },
                                label = {
                                    Text(
                                        text = if (alreadyInside) "${folder.name} ✓" else "${folder.name} (${folder.packages.size})",
                                        color = Color.White
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (alreadyInside) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        Color.White.copy(alpha = 0.14f)
                                    }
                                ),
                                shape = CircleShape,
                                modifier = Modifier.testTag("context_folder_target_${folder.id}")
                            )
                        }
                        AssistChip(
                            onClick = onCreateFolderWithApp,
                            leadingIcon = {
                                Icon(Icons.Rounded.CreateNewFolder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("+ New Folder", color = MaterialTheme.colorScheme.primary) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ),
                            shape = CircleShape,
                            modifier = Modifier.testTag("context_new_folder")
                        )
                    }
                }

                if (containingFolder != null) {
                    ContextMenuRow(
                        icon = Icons.Rounded.DriveFileMove,
                        label = "Move Out to Home Screen",
                        onClick = { onRemoveFromFolder(containingFolder.id) },
                        testTag = "context_remove_from_folder"
                    )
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
        containerColor = ObsidianSurface,
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD6DCE8),
        title = { Text("Rename ${app.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Leave empty to restore the original system name.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Custom Label") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text("Save", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.78f))
            }
        }
    )
}
