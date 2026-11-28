package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.model.AccentTheme
import com.example.model.FocusMode

@Composable
fun AetherTheme(
    accentTheme: AccentTheme = AccentTheme.AURORA_CYAN,
    focusMode: FocusMode = FocusMode.PERSONAL,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = if (accentTheme == AccentTheme.DYNAMIC_SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        val primaryAccent = when {
            focusMode == FocusMode.DEEP_FOCUS -> FocusDeepAccent
            focusMode == FocusMode.SLEEP -> FocusSleepAccent
            focusMode == FocusMode.WORK -> FocusWorkAccent
            else -> when (accentTheme) {
                AccentTheme.AURORA_CYAN -> AuroraCyan
                AccentTheme.SAPPHIRE_BLUE -> SapphireBlue
                AccentTheme.SOLAR_CORAL -> SolarCoral
                AccentTheme.EMERALD_MINT -> EmeraldMint
                AccentTheme.ELECTRIC_VIOLET -> ElectricViolet
                AccentTheme.OBSIDIAN_MONO -> ObsidianMono
                AccentTheme.DYNAMIC_SYSTEM -> AuroraCyan
            }
        }
        val secondaryAccent = when (accentTheme) {
            AccentTheme.SOLAR_CORAL -> ExpressiveGold
            AccentTheme.EMERALD_MINT -> AuroraCyan
            AccentTheme.OBSIDIAN_MONO -> Color(0xFF94A3B8)
            else -> SapphireBlue
        }
        darkColorScheme(
            primary = primaryAccent,
            onPrimary = Color(0xFF06101B),
            primaryContainer = primaryAccent.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = secondaryAccent,
            onSecondary = Color(0xFF06101B),
            secondaryContainer = secondaryAccent.copy(alpha = 0.18f),
            onSecondaryContainer = Color.White,
            tertiary = SolarCoral,
            background = ObsidianBase,
            onBackground = Color.White,
            surface = ObsidianSurface,
            onSurface = Color.White,
            surfaceVariant = ObsidianSurfaceVariant,
            onSurfaceVariant = Color(0xFFB8C4DC),
            outline = GlassStrokeSoft
        )
    }

    MaterialTheme(
        colorScheme = baseScheme,
        typography = AetherTypography,
        content = content
    )
}
