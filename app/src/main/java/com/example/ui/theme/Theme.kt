package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.example.model.AccentTheme
import com.example.model.FocusMode

@Composable
fun AetherTheme(
    accentTheme: AccentTheme = AccentTheme.SEPIA_BRONZE,
    customAccentColor: Long? = null,
    focusMode: FocusMode = FocusMode.PERSONAL,
    autoMatchWallpaperColors: Boolean = false,
    extractedPrimaryColor: Long? = null,
    extractedSecondaryColor: Long? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = if (!autoMatchWallpaperColors && accentTheme == AccentTheme.DYNAMIC_SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        val useExtracted = autoMatchWallpaperColors && extractedPrimaryColor != null && focusMode == FocusMode.PERSONAL
        val primaryAccent = when {
            focusMode == FocusMode.DEEP_FOCUS -> FocusDeepAccent
            focusMode == FocusMode.SLEEP -> FocusSleepAccent
            focusMode == FocusMode.WORK -> FocusWorkAccent
            useExtracted -> Color(extractedPrimaryColor)
            accentTheme == AccentTheme.CUSTOM_SPECTRUM && customAccentColor != null -> Color(customAccentColor)
            else -> when (accentTheme) {
                AccentTheme.SEPIA_BRONZE -> SepiaBronze
                AccentTheme.CRIMSON_GOLD -> AntiqueGoldLight
                AccentTheme.OCHRE_AMBER -> OchreAmber
                AccentTheme.AURORA_CYAN -> AuroraCyan
                AccentTheme.SAPPHIRE_BLUE -> SapphireBlue
                AccentTheme.SOLAR_CORAL -> SolarCoral
                AccentTheme.EMERALD_MINT -> EmeraldMint
                AccentTheme.ELECTRIC_VIOLET -> ElectricViolet
                AccentTheme.OBSIDIAN_MONO -> ObsidianMono
                AccentTheme.DYNAMIC_SYSTEM -> SepiaBronze
                AccentTheme.CUSTOM_SPECTRUM -> customAccentColor?.let { Color(it) } ?: AuroraCyan
            }
        }
        val surfaceTint = if (useExtracted || accentTheme == AccentTheme.CUSTOM_SPECTRUM) {
            lerp(ObsidianSurface, primaryAccent, 0.14f)
        } else {
            when (accentTheme) {
                AccentTheme.SEPIA_BRONZE -> SepiaSurface
                AccentTheme.CRIMSON_GOLD -> CrimsonSurface
                AccentTheme.OCHRE_AMBER -> OchreSurface
                else -> ObsidianSurface
            }
        }
        val secondaryAccent = if (useExtracted) {
            Color(extractedSecondaryColor ?: extractedPrimaryColor)
        } else if (accentTheme == AccentTheme.CUSTOM_SPECTRUM && customAccentColor != null) {
            lerp(Color(customAccentColor), Color.White, 0.35f)
        } else {
            when (accentTheme) {
                AccentTheme.SEPIA_BRONZE -> AntiqueGoldLight
                AccentTheme.CRIMSON_GOLD -> CrimsonVelvet
                AccentTheme.OCHRE_AMBER -> ParchmentCream
                AccentTheme.SOLAR_CORAL -> ExpressiveGold
                AccentTheme.EMERALD_MINT -> AuroraCyan
                AccentTheme.OBSIDIAN_MONO -> Color(0xFF94A3B8)
                else -> SapphireBlue
            }
        }
        darkColorScheme(
            primary = primaryAccent,
            onPrimary = Color(0xFF140E08),
            primaryContainer = primaryAccent.copy(alpha = 0.24f),
            onPrimaryContainer = Color.White,
            secondary = secondaryAccent,
            onSecondary = Color(0xFF140E08),
            secondaryContainer = secondaryAccent.copy(alpha = 0.24f),
            onSecondaryContainer = Color.White,
            tertiary = CrimsonVelvet,
            background = ObsidianBase,
            onBackground = Color.White,
            surface = surfaceTint,
            onSurface = Color.White,
            surfaceVariant = ObsidianSurfaceVariant,
            onSurfaceVariant = Color(0xFFD6CEC2),
            surfaceContainerLowest = ObsidianBase,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurfaceVariant,
            surfaceContainerHigh = Color(0xFF202A42),
            surfaceContainerHighest = Color(0xFF28334F),
            error = Color(0xFFF87171),
            onError = Color(0xFF2B0909),
            errorContainer = Color(0xFF5C1920),
            onErrorContainer = Color(0xFFFECACA),
            outline = GlassStrokeSoft
        )
    }

    MaterialTheme(
        colorScheme = baseScheme,
        typography = AetherTypography,
        content = content
    )
}
