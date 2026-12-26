package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val MulhimDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = GoldSoft,
    secondary = TealSecondary,
    onSecondary = ObsidianBg,
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = TealSecondary,
    tertiary = CoralTertiary,
    onTertiary = ObsidianBg,
    tertiaryContainer = CoralContainerDark,
    onTertiaryContainer = Color(0xFFFFD9DF),
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF25325C),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = ErrorRedDark,
    onError = Color(0xFF3E000A),
    errorContainer = Color(0xFF56131C),
    onErrorContainer = Color(0xFFFFDADC),
)

private val MulhimLightColorScheme = lightColorScheme(
    primary = GoldDeep,
    onPrimary = Color.White,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = Color(0xFF2F1D00),
    secondary = TealDeep,
    onSecondary = Color.White,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Color(0xFFBE123C),
    onTertiary = Color.White,
    tertiaryContainer = CoralContainerLight,
    onTertiaryContainer = Color(0xFF400011),
    background = CreamBg,
    onBackground = InkText,
    surface = CreamSurface,
    onSurface = InkText,
    surfaceVariant = CreamSurfaceHigh,
    onSurfaceVariant = InkMutedText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamBg,
    surfaceContainer = CreamSurfaceHigh,
    surfaceContainerHigh = CreamSurfaceHighest,
    surfaceContainerHighest = Color(0xFFDFD6C2),
    outline = CreamOutline,
    outlineVariant = Color(0xFFE6DEC9),
    error = ErrorRedLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

val MulhimShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MulhimTheme(
    darkTheme: Boolean = true, // Signature luxury obsidian studio experience by default
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MulhimDarkColorScheme else MulhimLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MulhimTypography,
        shapes = MulhimShapes,
        content = content,
    )
}
