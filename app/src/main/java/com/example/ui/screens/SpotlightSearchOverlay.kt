package com.example.ui.screens

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppEntry
import com.example.model.LauncherUiState
import com.example.model.StudioTab
import com.example.ui.components.AppIconTile
import com.example.ui.components.LiquidGlassSurface

private data class SpotlightSystemAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onTrigger: () -> Unit
)

@Composable
fun SpotlightSearchOverlay(
    uiState: LauncherUiState,
    mathResult: String?,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenStudio: (StudioTab) -> Unit,
    onOpenControlCenter: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onWebSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val matchingApps = remember(uiState.allApps, config.hiddenPackages, uiState.searchQuery) {
        val visible = uiState.allApps.filter { it.packageName !in config.hiddenPackages }
        if (uiState.searchQuery.isBlank()) visible.take(12)
        else visible.filter {
            it.displayName.contains(uiState.searchQuery, ignoreCase = true) ||
                it.category.title.contains(uiState.searchQuery, ignoreCase = true)
        }.take(20)
    }

    val systemActions = remember(uiState.searchQuery) {
        val all = listOf(
            SpotlightSystemAction("System Customization Studio", "Wallpapers, Liquid Glass, Icons & Gestures", Icons.Rounded.DashboardCustomize) {
                onOpenStudio(StudioTab.PRESETS)
            },
            SpotlightSystemAction("Control Center", "Brightness, Volume, Focus & Quick Tiles", Icons.Rounded.Tune) {
                onOpenControlCenter()
            },
            SpotlightSystemAction("Toggle Flashlight", "Turn camera torch on or off", Icons.Rounded.FlashlightOn) {
                onToggleTorch()
            },
            SpotlightSystemAction("Set Default Home Launcher", "Choose Aether as your phone Home app", Icons.Rounded.Home) {
                onOpenDefaultLauncher()
            },
            SpotlightSystemAction("Android Display Settings", "System brightness, dark theme & screen", Icons.Rounded.Settings) {
                onOpenSystemSettings(Settings.ACTION_DISPLAY_SETTINGS)
            }
        )
        if (uiState.searchQuery.isBlank()) all.take(3)
        else all.filter {
            it.title.contains(uiState.searchQuery, ignoreCase = true) ||
                it.subtitle.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xC6050811))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(top = statusTop + 14.dp, bottom = navBottom + 14.dp, start = 16.dp, end = 16.dp)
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
            // Search Input Pill
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            stringResource(R.string.search_apps_hint),
                            color = Color.White.copy(alpha = 0.58f)
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (uiState.searchQuery.isNotEmpty()) onQueryChange("") else onDismiss()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close Spotlight", tint = Color.White)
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

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // Instant Calculator Result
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
                                    Text(uiState.searchQuery, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                                    Text("= $mathResult", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                // Matching Applications Strip
                if (matchingApps.isNotEmpty()) {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(26.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (uiState.searchQuery.isBlank()) "Suggested Apps" else "Applications",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(matchingApps, key = { it.packageName }) { app ->
                                        AppIconTile(
                                            app = app,
                                            iconBitmap = uiState.appIcons[app.packageName],
                                            config = config.copy(showAppLabels = true),
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick System Actions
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
                                Text(action.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                            }
                        }
                    }
                }

                // Web Search Fallback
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
                }
            }
        }
    }
}
