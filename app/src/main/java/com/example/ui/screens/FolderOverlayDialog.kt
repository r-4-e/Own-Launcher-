package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AppEntry
import com.example.model.HomeFolder
import com.example.model.LauncherUiState
import com.example.security.LockSecurityUtils
import com.example.ui.components.AppIconTile
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.resolveIconShape
import kotlinx.coroutines.launch

@Composable
fun FolderOverlayDialog(
    folder: HomeFolder,
    uiState: LauncherUiState,
    totalHomePages: Int,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onRemoveAppFromFolder: (String, String) -> Unit,
    onSetFolderApps: (String, List<String>) -> Unit,
    onToggleFolderSize: (String) -> Unit,
    onMoveFolder: (String, Int, Int?) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val config = uiState.config
    val appMap = remember(uiState.allApps) { uiState.allApps.associateBy { it.packageName } }
    val folderApps = remember(folder.packages, config.hiddenPackages, appMap) {
        folder.packages
            .filter { it !in config.hiddenPackages }
            .mapNotNull { appMap[it] }
            .take(LockSecurityUtils.MAX_FOLDER_APPS)
    }
    val folderPages = remember(folderApps) {
        folderApps.chunked(LockSecurityUtils.FOLDER_APPS_PER_PAGE).ifEmpty { listOf(emptyList()) }
    }
    val folderPagerState = rememberPagerState(pageCount = { folderPages.size })

    var isEditingTitle by remember(folder.id) { mutableStateOf(false) }
    var isEditingItems by remember(folder.id) { mutableStateOf(false) }
    var isAddingApps by remember(folder.id) { mutableStateOf(false) }
    var appFilterQuery by remember(folder.id) { mutableStateOf("") }
    var draftName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }
    var draftPackages by remember(folder.id, folder.packages) {
        mutableStateOf(folder.packages.take(LockSecurityUtils.MAX_FOLDER_APPS))
    }

    val selectableApps = remember(uiState.allApps, config.hiddenPackages, appFilterQuery) {
        val visible = uiState.allApps.filter { it.packageName !in config.hiddenPackages }
        if (appFilterQuery.isBlank()) visible
        else visible.filter { it.displayName.contains(appFilterQuery.trim(), ignoreCase = true) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x96060912))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(horizontal = 20.dp, vertical = 28.dp)
            .testTag("folder_overlay_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume clicks */ },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isEditingTitle) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f).testTag("folder_rename_input")
                        )
                        IconButton(
                            onClick = {
                                onRenameFolder(folder.id, draftName)
                                isEditingTitle = false
                            },
                            modifier = Modifier.testTag("folder_rename_save")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Save folder name", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.clickable { isEditingTitle = true }
                    )
                    IconButton(
                        onClick = { isEditingTitle = true },
                        modifier = Modifier.size(32.dp).testTag("folder_edit_name_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename folder",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            LiquidGlassSurface(
                shape = RoundedCornerShape(32.dp),
                glassIntensity = config.glassIntensity.coerceAtLeast(0.78f),
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 520.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Folder layout & page controls bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onToggleFolderSize(folder.id) },
                            shape = CircleShape,
                            color = if (folder.isLarge2x2) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.testTag("folder_toggle_size_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.GridView,
                                    contentDescription = "Toggle folder grid size",
                                    tint = if (folder.isLarge2x2) MaterialTheme.colorScheme.primary else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (folder.isLarge2x2) "2×2 Large" else "1×1 Compact",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (folder.isLarge2x2) MaterialTheme.colorScheme.primary else Color.White
                                )
                            }
                        }

                        Surface(
                            onClick = { onMoveFolder(folder.id, -1, null) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.testTag("folder_move_earlier")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Move folder earlier",
                                tint = Color.White,
                                modifier = Modifier.padding(6.dp).size(16.dp)
                            )
                        }
                        Surface(
                            onClick = { onMoveFolder(folder.id, 1, null) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.testTag("folder_move_later")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Move folder later",
                                tint = Color.White,
                                modifier = Modifier.padding(6.dp).size(16.dp)
                            )
                        }

                        val pageCount = totalHomePages.coerceAtLeast(1)
                        for (p in 0 until pageCount) {
                            val active = folder.pageIndex == p
                            Surface(
                                onClick = { onMoveFolder(folder.id, 0, p) },
                                shape = CircleShape,
                                color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.testTag("folder_page_chip_$p")
                            ) {
                                Text(
                                    text = "P${p + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (isAddingApps) {
                        OutlinedTextField(
                            value = appFilterQuery,
                            onValueChange = { appFilterQuery = it },
                            placeholder = { Text("Search apps to include…", color = Color.White.copy(alpha = 0.55f)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("folder_add_apps_search")
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(selectableApps, key = { it.packageName }) { app ->
                                val selected = app.packageName in draftPackages
                                val iconBmp = uiState.appIcons[app.packageName]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                                            else Color.White.copy(alpha = 0.06f)
                                        )
                                        .clickable {
                                            draftPackages = if (selected) {
                                                draftPackages - app.packageName
                                            } else if (draftPackages.size < LockSecurityUtils.MAX_FOLDER_APPS) {
                                                draftPackages + app.packageName
                                            } else {
                                                draftPackages
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("folder_pick_app_${app.packageName}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val shape = resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
                                    if (iconBmp != null) {
                                        Image(
                                            bitmap = iconBmp,
                                            contentDescription = app.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(34.dp).clip(shape)
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(30.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.category.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.6f)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (selected) "Selected" else "Not selected",
                                        tint = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    draftPackages = folder.packages
                                    isAddingApps = false
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    onSetFolderApps(folder.id, draftPackages.take(LockSecurityUtils.MAX_FOLDER_APPS))
                                    isAddingApps = false
                                },
                                modifier = Modifier.weight(1f).testTag("folder_save_apps_button")
                            ) {
                                Text("Save (${draftPackages.size}/${LockSecurityUtils.MAX_FOLDER_APPS})")
                            }
                        }
                    } else {
                        HorizontalPager(
                            state = folderPagerState,
                            beyondViewportPageCount = 1,
                            flingBehavior = PagerDefaults.flingBehavior(
                                state = folderPagerState,
                                snapAnimationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(306.dp)
                                .testTag("folder_apps_pager")
                        ) { pageIdx ->
                            val pageApps = folderPages.getOrElse(pageIdx) { emptyList() }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (rowIdx in 0 until 3) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        for (colIdx in 0 until 3) {
                                            val app = pageApps.getOrNull(rowIdx * 3 + colIdx)
                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (app != null) {
                                                    AppIconTile(
                                                        app = app,
                                                        iconBitmap = uiState.appIcons[app.packageName],
                                                        config = config.copy(showAppLabels = true),
                                                        isEditMode = isEditingItems,
                                                        notificationCount = uiState.liveActivity.notificationCounts[app.packageName] ?: 0,
                                                        onRemoveFromHome = { onRemoveAppFromFolder(folder.id, app.packageName) },
                                                        onClick = { onLaunchApp(app) },
                                                        onLongClick = { onLongPressApp(app) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (folderPages.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    repeat(folderPages.size) { idx ->
                                        val active = folderPagerState.currentPage == idx
                                        Box(
                                            modifier = Modifier
                                                .size(if (active) 7.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(if (active) Color.White else Color.White.copy(alpha = 0.35f))
                                                .clickable {
                                                    scope.launch { folderPagerState.animateScrollToPage(idx) }
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    draftPackages = folder.packages.take(LockSecurityUtils.MAX_FOLDER_APPS)
                                    isAddingApps = true
                                    isEditingItems = false
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.testTag("folder_add_apps_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                    Text("Add Apps", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            Surface(
                                onClick = { isEditingItems = !isEditingItems },
                                shape = CircleShape,
                                color = if (isEditingItems) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("folder_move_out_button")
                            ) {
                                Text(
                                    text = if (isEditingItems) "Done" else "Move Out",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isEditingItems) MaterialTheme.colorScheme.onPrimary else Color.White,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }

                            Surface(
                                onClick = { onDeleteFolder(folder.id) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                modifier = Modifier.testTag("folder_ungroup_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(14.dp))
                                    Text("Ungroup", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }

                            Surface(
                                onClick = onDismiss,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("folder_close_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close folder", tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("Close", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateFolderDialog(
    uiState: LauncherUiState,
    totalHomePages: Int,
    initialSelectedPackages: List<String> = emptyList(),
    onCreateFolder: (name: String, packages: List<String>, pageIndex: Int, isLarge2x2: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val config = uiState.config
    var folderName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPackages by remember(initialSelectedPackages) {
        mutableStateOf(initialSelectedPackages.distinct().take(LockSecurityUtils.MAX_FOLDER_APPS))
    }
    var targetPage by remember { mutableIntStateOf(0) }
    var isLarge2x2 by remember { mutableStateOf(false) }

    val filteredApps = remember(uiState.allApps, config.hiddenPackages, searchQuery) {
        val visible = uiState.allApps.filter { it.packageName !in config.hiddenPackages }
        if (searchQuery.isBlank()) visible
        else visible.filter { it.displayName.contains(searchQuery.trim(), ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            glassIntensity = 0.90f,
            specularBorders = true,
            blendPreset = config.blendPreset,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .testTag("create_folder_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("New Home Folder", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel folder creation", tint = Color.White)
                    }
                }

                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder Name") },
                    placeholder = { Text("e.g. Socials, Work, Study") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("create_folder_name_input")
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !isLarge2x2,
                        onClick = { isLarge2x2 = false },
                        label = { Text("1×1 Compact") },
                        shape = CircleShape
                    )
                    FilterChip(
                        selected = isLarge2x2,
                        onClick = { isLarge2x2 = true },
                        label = { Text("2×2 Large") },
                        shape = CircleShape
                    )
                    val pages = totalHomePages.coerceAtLeast(1)
                    for (p in 0 until pages) {
                        FilterChip(
                            selected = targetPage == p,
                            onClick = { targetPage = p },
                            label = { Text("Page ${p + 1}") },
                            shape = CircleShape
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Select apps (${selectedPackages.size}/${LockSecurityUtils.MAX_FOLDER_APPS})…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("create_folder_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val selected = app.packageName in selectedPackages
                        val bmp = uiState.appIcons[app.packageName]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .clickable {
                                    selectedPackages = if (selected) {
                                        selectedPackages - app.packageName
                                    } else if (selectedPackages.size < LockSecurityUtils.MAX_FOLDER_APPS) {
                                        selectedPackages + app.packageName
                                    } else {
                                        selectedPackages
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("create_folder_app_${app.packageName}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val iconShape = resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(32.dp).clip(iconShape)
                                )
                            } else {
                                Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Text(
                                text = app.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.45f)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onCreateFolder(
                            folderName.ifBlank { "Folder" },
                            selectedPackages,
                            targetPage,
                            isLarge2x2
                        )
                    },
                    enabled = selectedPackages.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("create_folder_confirm_button")
                ) {
                    Text("Create Folder (${selectedPackages.size} apps)")
                }
            }
        }
    }
}
