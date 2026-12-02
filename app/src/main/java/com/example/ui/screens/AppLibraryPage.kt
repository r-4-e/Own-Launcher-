package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.LauncherUiState
import com.example.ui.components.AppIconTile
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NotificationBadgeBubble
import com.example.ui.components.resolveIconShape

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppLibraryPage(
    uiState: LauncherUiState,
    mathResult: String?,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenCategory: (AppCategory) -> Unit = {},
    onOpenAllApps: () -> Unit = {},
    onWebSearch: (String) -> Unit,
    onMapsSearch: (String) -> Unit,
    onDialNumber: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    var showAlphabeticalInline by remember { mutableStateOf(false) }
    var expandedLibraryGroup by remember { mutableStateOf<Pair<String, List<AppEntry>>?>(null) }

    val visibleApps = remember(uiState.allApps, config.hiddenPackages) {
        uiState.allApps.filter { it.packageName !in config.hiddenPackages }
    }

    val suggestedApps = remember(visibleApps, config.appLaunchCounts) {
        visibleApps.sortedWith(
            compareByDescending<AppEntry> { config.appLaunchCounts[it.packageName] ?: 0 }
                .thenBy { it.displayName.lowercase() }
        )
    }

    val recentlyAddedApps = remember(visibleApps) {
        val nonSystem = visibleApps.filterNot { it.isSystemApp }
        (if (nonSystem.size >= 4) nonSystem else visibleApps).asReversed()
    }

    val grouped = remember(visibleApps) {
        AppCategory.entries.mapNotNull { category ->
            val list = visibleApps.filter { it.category == category }
            if (list.isEmpty()) null else category to list
        }
    }
    val folderRows = remember(grouped) { grouped.chunked(2) }

    val matchingApps = remember(suggestedApps, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) {
            suggestedApps
        } else {
            val q = uiState.searchQuery.trim()
            suggestedApps.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.category.title.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }.sortedByDescending {
                it.displayName.startsWith(q, ignoreCase = true)
            }
        }
    }

    val isPhoneNumberQuery = remember(uiState.searchQuery) {
        val trimmed = uiState.searchQuery.trim()
        val digitCount = trimmed.count { it.isDigit() }
        digitCount >= 3 && trimmed.all { it.isDigit() || it in "+- ()" }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .testTag("app_library_page"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Smart Search Capsule + A-Z Toggle Header (Authentic iOS 18/26 App Library)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_library_smart_search")
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                text = "App Library",
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Smart search",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = Color.White)
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    onClick = { showAlphabeticalInline = !showAlphabeticalInline },
                    shape = CircleShape,
                    color = if (showAlphabeticalInline) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.testTag("app_library_az_toggle")
                ) {
                    Text(
                        text = if (showAlphabeticalInline) "Folders" else "A–Z",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showAlphabeticalInline) MaterialTheme.colorScheme.onPrimary else Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                    )
                }
            }

            if (uiState.searchQuery.isBlank()) {
                if (showAlphabeticalInline) {
                    val sortedAZ = remember(visibleApps) {
                        visibleApps.sortedBy { it.displayName.lowercase() }
                    }
                    val sections = remember(sortedAZ) {
                        sortedAZ.groupBy { app ->
                            val ch = app.displayName.firstOrNull()?.uppercaseChar() ?: '#'
                            if (ch in 'A'..'Z') ch else '#'
                        }
                    }
                    val azIconShape = remember(config.iconShape, config.iconCornerRadiusFraction) {
                        resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("app_library_az_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        sections.forEach { (letter, appsInSection) ->
                            item(key = "header_$letter") {
                                Text(
                                    text = letter.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 6.dp, top = 6.dp)
                                )
                            }
                            items(appsInSection, key = { it.packageName }) { app ->
                                val badge = uiState.liveActivity.notificationCounts[app.packageName] ?: 0
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    glassIntensity = config.glassIntensity,
                                    specularBorders = false,
                                    blendPreset = config.blendPreset,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onLaunchApp(app) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        val bmp = uiState.appIcons[app.packageName]
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = app.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(40.dp).clip(azIconShape)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(34.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.displayName, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                            Text(app.category.title, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                                        }
                                        if (config.showNotificationBadges && badge > 0) {
                                            NotificationBadgeBubble(count = badge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 18.dp)
                    ) {
                        if (config.recentSearches.isNotEmpty()) {
                            item {
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    glassIntensity = config.glassIntensity,
                                    specularBorders = config.specularBorders,
                                    blendPreset = config.blendPreset,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                Text("Recent Searches", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            }
                                            TextButton(onClick = onClearRecentSearches) {
                                                Text("Clear", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            config.recentSearches.forEach { term ->
                                                AssistChip(
                                                    onClick = { onQueryChange(term) },
                                                    label = { Text(term, color = Color.White) },
                                                    colors = AssistChipDefaults.assistChipColors(
                                                        containerColor = Color.White.copy(alpha = 0.12f)
                                                    ),
                                                    shape = CircleShape
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Top Smart iOS Row: Suggestions & Recently Added
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    IosLibraryCategoryFolderCard(
                                        title = "Suggestions",
                                        apps = suggestedApps,
                                        uiState = uiState,
                                        onLaunchApp = onLaunchApp,
                                        onLongPressApp = onLongPressApp,
                                        onOpenCategory = { expandedLibraryGroup = "Suggestions" to suggestedApps.take(16) },
                                        testTag = "library_folder_SUGGESTIONS"
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    IosLibraryCategoryFolderCard(
                                        title = "Recently Added",
                                        apps = recentlyAddedApps,
                                        uiState = uiState,
                                        onLaunchApp = onLaunchApp,
                                        onLongPressApp = onLongPressApp,
                                        onOpenCategory = { expandedLibraryGroup = "Recently Added" to recentlyAddedApps.take(16) },
                                        testTag = "library_folder_RECENTLY_ADDED"
                                    )
                                }
                            }
                        }

                        items(
                            items = folderRows,
                            key = { pair -> "row_${pair.first().first.name}" }
                        ) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                pair.forEach { (category, apps) ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        IosLibraryCategoryFolderCard(
                                            title = category.title,
                                            apps = apps,
                                            uiState = uiState,
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = onLongPressApp,
                                            onOpenCategory = { expandedLibraryGroup = category.title to apps },
                                            testTag = "library_folder_${category.name}"
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (mathResult != null) {
                        item {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(24.dp),
                                glassIntensity = config.glassIntensity,
                                specularBorders = config.specularBorders,
                                blendPreset = config.blendPreset,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Calculate, null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Column {
                                        Text(uiState.searchQuery, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                                        Text("= $mathResult", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    if (matchingApps.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "MATCHING APPS (${matchingApps.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White.copy(alpha = 0.90f),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                matchingApps.take(24).chunked(4).forEach { rowApps ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowApps.forEach { app ->
                                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                                AppIconTile(
                                                    app = app,
                                                    iconBitmap = uiState.appIcons[app.packageName],
                                                    config = config,
                                                    showLabel = true,
                                                    notificationCount = uiState.liveActivity.notificationCounts[app.packageName] ?: 0,
                                                    onClick = { onLaunchApp(app) },
                                                    onLongClick = { onLongPressApp(app) }
                                                )
                                            }
                                        }
                                        repeat(4 - rowApps.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isPhoneNumberQuery) {
                        item {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(22.dp),
                                glassIntensity = config.glassIntensity,
                                specularBorders = config.specularBorders,
                                blendPreset = config.blendPreset,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDialNumber(uiState.searchQuery.trim()) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Phone, null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Call ${uiState.searchQuery.trim()}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                            }
                        }
                    }

                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onWebSearch(uiState.searchQuery) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Public, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Search web for \"${uiState.searchQuery}\"", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                        }
                    }

                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMapsSearch(uiState.searchQuery) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Map, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Find \"${uiState.searchQuery}\" in Maps", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Inline iOS App Library Category Folder Popup (replaces Android App Drawer!)
        AnimatedVisibility(
            visible = expandedLibraryGroup != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            expandedLibraryGroup?.let { (groupTitle, groupApps) ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x98060912))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { expandedLibraryGroup = null }
                        .padding(horizontal = 20.dp, vertical = 28.dp)
                        .testTag("app_library_category_overlay"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = groupTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(32.dp),
                            glassIntensity = config.glassIntensity.coerceAtLeast(0.80f),
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 460.dp)
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(groupApps, key = { it.packageName }) { app ->
                                    AppIconTile(
                                        app = app,
                                        iconBitmap = uiState.appIcons[app.packageName],
                                        config = config,
                                        showLabel = true,
                                        notificationCount = uiState.liveActivity.notificationCounts[app.packageName] ?: 0,
                                        onClick = {
                                            expandedLibraryGroup = null
                                            onLaunchApp(app)
                                        },
                                        onLongClick = { onLongPressApp(app) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosLibraryCategoryFolderCard(
    title: String,
    apps: List<AppEntry>,
    uiState: LauncherUiState,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenCategory: () -> Unit,
    testTag: String
) {
    val config = uiState.config
    val haptic = LocalHapticFeedback.current
    val iconShape = remember(config.iconShape, config.iconCornerRadiusFraction) {
        resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
    }
    val clusterContainerShape = remember { RoundedCornerShape(14.dp) }
    val miniCellShape = remember { RoundedCornerShape(5.dp) }
    val topThree = apps.take(3)
    val clusterFour = apps.drop(3).take(4)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            glassIntensity = config.glassIntensity.coerceAtLeast(0.76f),
            specularBorders = config.specularBorders,
            blendPreset = config.blendPreset,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clickable { onOpenCategory() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (slot in 0..1) {
                        LibraryDirectSlot(
                            app = topThree.getOrNull(slot),
                            iconBitmap = topThree.getOrNull(slot)?.let { uiState.appIcons[it.packageName] },
                            badgeCount = topThree.getOrNull(slot)?.let { uiState.liveActivity.notificationCounts[it.packageName] ?: 0 } ?: 0,
                            showBadges = config.showNotificationBadges,
                            iconShape = iconShape,
                            onClick = {
                                topThree.getOrNull(slot)?.let { app ->
                                    if (config.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLaunchApp(app)
                                }
                            },
                            onLongClick = { topThree.getOrNull(slot)?.let(onLongPressApp) },
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val third = topThree.getOrNull(2)
                    LibraryDirectSlot(
                        app = third,
                        iconBitmap = third?.let { uiState.appIcons[it.packageName] },
                        badgeCount = third?.let { uiState.liveActivity.notificationCounts[it.packageName] ?: 0 } ?: 0,
                        showBadges = config.showNotificationBadges,
                        iconShape = iconShape,
                        onClick = {
                            if (third != null) {
                                if (config.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLaunchApp(third)
                            }
                        },
                        onLongClick = { third?.let(onLongPressApp) },
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )

                    // Bottom-right 2x2 mini-cluster (tapping opens full category right inside App Library)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(clusterContainerShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onOpenCategory() }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (r in 0 until 2) {
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    for (c in 0 until 2) {
                                        val mini = clusterFour.getOrNull(r * 2 + c)
                                        val miniBmp = mini?.let { uiState.appIcons[it.packageName] }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(miniCellShape)
                                                .background(if (mini != null) Color.White.copy(alpha = 0.14f) else Color.Transparent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (miniBmp != null) {
                                                Image(
                                                    bitmap = miniBmp,
                                                    contentDescription = mini.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(miniCellShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Authentic iOS category label centered BELOW the folder card
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryDirectSlot(
    app: AppEntry?,
    iconBitmap: ImageBitmap?,
    badgeCount: Int,
    showBadges: Boolean,
    iconShape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (app == null) {
        Spacer(modifier = modifier)
        return
    }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopEnd
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(iconShape)
                .background(Color.White.copy(alpha = 0.12f))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(iconShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = app.displayName,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        if (showBadges && badgeCount > 0) {
            NotificationBadgeBubble(
                count = badgeCount,
                modifier = Modifier.offset(x = 4.dp, y = (-4).dp)
            )
        }
    }
}
