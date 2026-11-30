package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AestheticThemePack
import com.example.model.AppEntry
import com.example.model.LauncherUiState
import com.example.model.StudioTab
import com.example.ui.components.AppIconTile
import com.example.ui.components.LiquidGlassSurface

private data class SpotlightSystemAction(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val onTrigger: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpotlightSearchOverlay(
    uiState: LauncherUiState,
    mathResult: String?,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenStudio: (StudioTab) -> Unit,
    onOpenAddWidget: () -> Unit,
    onApplyThemePack: (AestheticThemePack) -> Unit,
    onOpenControlCenter: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onWebSearch: (String) -> Unit,
    onMapsSearch: (String) -> Unit,
    onDialNumber: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val focusRequester = remember { FocusRequester() }
    var showAllApps by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val matchingApps = remember(uiState.allApps, config.hiddenPackages, config.appLaunchCounts, uiState.searchQuery) {
        val visible = uiState.allApps.filter { it.packageName !in config.hiddenPackages }
        val sortedByUsage = visible.sortedWith(
            compareByDescending<AppEntry> { config.appLaunchCounts[it.packageName] ?: 0 }
                .thenBy { it.displayName.lowercase() }
        )
        if (uiState.searchQuery.isBlank()) {
            sortedByUsage
        } else {
            val q = uiState.searchQuery.trim()
            sortedByUsage.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.category.title.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }.sortedByDescending {
                it.displayName.startsWith(q, ignoreCase = true)
            }
        }
    }

    val displayedApps = remember(matchingApps, showAllApps, uiState.searchQuery) {
        if (uiState.searchQuery.isNotBlank() || showAllApps) matchingApps.take(24) else matchingApps.take(8)
    }

    val isPhoneNumberQuery = remember(uiState.searchQuery) {
        val trimmed = uiState.searchQuery.trim()
        val digitCount = trimmed.count { it.isDigit() }
        digitCount >= 3 && trimmed.all { it.isDigit() || it in "+- ()" }
    }

    val systemActions = remember(uiState.searchQuery) {
        val all = listOf(
            SpotlightSystemAction(
                title = "Add Custom Image Widget",
                subtitle = "Create a home widget with a phone photo or art frame",
                keywords = "widget photo image custom frame add",
                icon = Icons.Rounded.AddPhotoAlternate
            ) { onOpenAddWidget() },
            SpotlightSystemAction(
                title = "Change Wallpaper & Liquid Glass",
                subtitle = "Pick a photo, theme wallpaper or adjust frost depth",
                keywords = "wallpaper background photo glass blur",
                icon = Icons.Rounded.Wallpaper
            ) { onOpenStudio(StudioTab.GLASS_WALL) },
            SpotlightSystemAction(
                title = "Theme: Orion 6 × iOS 26",
                subtitle = "Vivid liquid glass, full-color squircles & atomic bar",
                keywords = "orion origin ios 26 vivid theme",
                icon = Icons.Rounded.AutoAwesome
            ) { onApplyThemePack(AestheticThemePack.ORIGIN_IOS_FUSION) },
            SpotlightSystemAction(
                title = "Theme: Ochre Fresco",
                subtitle = "Baroque ceiling art & glowing warm amber icons",
                keywords = "ochre fresco baroque flower theme aesthetic",
                icon = Icons.Rounded.AutoAwesome
            ) { onApplyThemePack(AestheticThemePack.OCHRE_FRESCO) },
            SpotlightSystemAction(
                title = "Theme: Crimson Velvet",
                subtitle = "Gilded gold frames, damask wallpaper & parchment serif",
                keywords = "crimson velvet gold theme aesthetic pack",
                icon = Icons.Rounded.AutoAwesome
            ) { onApplyThemePack(AestheticThemePack.CRIMSON_VELVET) },
            SpotlightSystemAction(
                title = "Set Aether as Default Home",
                subtitle = "Take over your device's default home launcher",
                keywords = "default home launcher takeover",
                icon = Icons.Rounded.Home
            ) { onOpenDefaultLauncher() },
            SpotlightSystemAction(
                title = "System Customization Studio",
                subtitle = "Themes, Icons, Clock, Lock Screen & Gestures",
                keywords = "studio customize icons clock lock gestures",
                icon = Icons.Rounded.DashboardCustomize
            ) { onOpenStudio(StudioTab.PRESETS) },
            SpotlightSystemAction(
                title = "Control Center",
                subtitle = "Brightness, Volume, Focus & Quick Tiles",
                keywords = "control center brightness volume focus",
                icon = Icons.Rounded.Tune
            ) { onOpenControlCenter() },
            SpotlightSystemAction(
                title = "Toggle Flashlight",
                subtitle = "Turn camera torch on or off",
                keywords = "flashlight torch light",
                icon = Icons.Rounded.FlashlightOn
            ) { onToggleTorch() },
            SpotlightSystemAction(
                title = "Android Display Settings",
                subtitle = "System brightness, dark theme & screen",
                keywords = "android settings display screen",
                icon = Icons.Rounded.Settings
            ) { onOpenSystemSettings(Settings.ACTION_DISPLAY_SETTINGS) }
        )
        if (uiState.searchQuery.isBlank()) {
            all.take(3)
        } else {
            val q = uiState.searchQuery.trim()
            all.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.subtitle.contains(q, ignoreCase = true) ||
                    it.keywords.contains(q, ignoreCase = true)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x9E070B14))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(top = statusTop + 12.dp, bottom = navBottom + 12.dp, start = 16.dp, end = 16.dp)
            .testTag("spotlight_search_overlay"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* keep focus inside */ },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Smart Search Bar + Quick Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                "Search apps, tools & web",
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                if (uiState.searchQuery.isNotEmpty()) onQueryChange("") else onDismiss()
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close Smart Search", tint = Color.White)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("spotlight_input")
                    )
                }

                IconButton(
                    onClick = { onOpenStudio(StudioTab.PRESETS) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("spotlight_menu_button")
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Open System Studio", tint = Color.White)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // ALL APPS 4-column vibrant grid (matching user screenshot)
                if (displayedApps.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (uiState.searchQuery.isBlank()) "ALL APPS" else "MATCHING APPS",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        letterSpacing = 1.2.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White.copy(alpha = 0.90f)
                                )
                                if (uiState.searchQuery.isBlank() && matchingApps.size > 8) {
                                    Text(
                                        text = if (showAllApps) "Show less" else "Show more",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { showAllApps = !showAllApps }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("spotlight_show_more")
                                    )
                                }
                            }

                            val rows = displayedApps.chunked(4)
                            rows.forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowApps.forEach { app ->
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            AppIconTile(
                                                app = app,
                                                iconBitmap = uiState.appIcons[app.packageName],
                                                config = config.copy(showAppLabels = true),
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

                // Instant Calculator & Unit Conversion Result
                if (mathResult != null) {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier.fillMaxWidth().testTag("spotlight_math_card")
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

                // Recent Searches Chips when idle
                if (uiState.searchQuery.isBlank() && config.recentSearches.isNotEmpty()) {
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

                // Dial Phone Number Action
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
                                .testTag("spotlight_dial_number")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Phone, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Call ${uiState.searchQuery.trim()}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("Open phone dialer", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f))
                                }
                            }
                        }
                    }
                }

                // Quick Smart Launcher Commands
                items(systemActions) { action ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { action.onTrigger() }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(action.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column {
                                Text(action.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(action.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f))
                            }
                        }
                    }
                }

                // Web Search & Maps Actions
                if (uiState.searchQuery.isNotBlank()) {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onWebSearch(uiState.searchQuery) }
                                .testTag("spotlight_web_search")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Public, null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Search web for \"${uiState.searchQuery}\"",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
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
                                .testTag("spotlight_maps_search")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Map, null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Find \"${uiState.searchQuery}\" in Maps",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
