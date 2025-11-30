package com.threshwallet.app.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ============================================================================
// LIGHT COLOR SCHEME - Warm Gold Premium
// ============================================================================
private val LightColorScheme = lightColorScheme(
    // Primary - Rich Gold
    primary = Primary,
    onPrimary = Color.White,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = PrimaryDark,

    // Secondary - Warm Stone
    secondary = Secondary,
    onSecondary = Color.White,
    secondaryContainer = SurfaceVariant,
    onSecondaryContainer = TextPrimary,

    // Tertiary - Bronze Accent
    tertiary = Accent,
    onTertiary = Color.White,
    tertiaryContainer = AccentLight.copy(alpha = 0.15f),
    onTertiaryContainer = AccentDark,

    // Error
    error = Error,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorDark,

    // Background & Surface - Warm off-whites
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary,

    // Others
    outline = Border,
    outlineVariant = Border.copy(alpha = 0.5f),
    inverseSurface = BackgroundDark,
    inverseOnSurface = TextPrimaryDark,
    inversePrimary = PrimaryLight,
    scrim = Overlay
)

// ============================================================================
// DARK COLOR SCHEME - Rich Dark Gold
// ============================================================================
private val DarkColorScheme = darkColorScheme(
    // Primary - Bright Gold on dark
    primary = PrimaryLight,
    onPrimary = PrimaryContainerDark,
    primaryContainer = PrimaryDark,
    onPrimaryContainer = PrimaryContainer,

    // Secondary
    secondary = SecondaryLight,
    onSecondary = BackgroundDark,
    secondaryContainer = SecondaryDark,
    onSecondaryContainer = TextPrimaryDark,

    // Tertiary - Copper Accent
    tertiary = AccentLight,
    onTertiary = BackgroundDark,
    tertiaryContainer = AccentDark.copy(alpha = 0.3f),
    onTertiaryContainer = AccentLight,

    // Error
    error = ErrorLight,
    onError = ErrorDark,
    errorContainer = Error.copy(alpha = 0.2f),
    onErrorContainer = ErrorLight,

    // Background & Surface - Warm dark
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,

    // Others
    outline = BorderDark,
    outlineVariant = BorderDark.copy(alpha = 0.5f),
    inverseSurface = Surface,
    inverseOnSurface = TextPrimary,
    inversePrimary = Primary,
    scrim = Overlay
)

// ============================================================================
// THEME COMPOSABLE
// ============================================================================
@Composable
fun SSWalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Status bar: Dark warm surface in dark mode, rich gold in light mode
            window.statusBarColor = if (darkTheme) {
                colorScheme.surface.toArgb()
            } else {
                PrimaryDark.toArgb()  // Deeper gold for status bar
            }
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Backward compatibility alias
@Composable
fun ThreshWalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) = SSWalletTheme(darkTheme = darkTheme, content = content)
