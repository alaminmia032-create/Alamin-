package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AppBrandingConfig

enum class ThemeMode(val labelBn: String) {
    SYSTEM("সিস্টেম"),
    LIGHT("লাইট"),
    DARK("ডার্ক")
}

fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim()
    if (!clean.matches(Regex("^#[0-9A-Fa-f]{6}$"))) return null
    return try {
        val value = clean.substring(1).toLong(16)
        Color(0xFF000000L or value)
    } catch (_: Exception) {
        null
    }
}

private fun buildLightScheme(primary: Color, accent: Color): ColorScheme {
    val onPrimary = if (primary.luminance() > 0.55f) Color(0xFF102018) else Color.White
    val onSecondary = if (accent.luminance() > 0.45f) Color(0xFF241A00) else Color.White
    val primaryContainer = lerp(primary, Color.White, 0.82f)
    val onPrimaryContainer = lerp(primary, Color.Black, 0.42f)
    val secondaryContainer = lerp(accent, Color.White, 0.82f)
    val onSecondaryContainer = lerp(accent, Color.Black, 0.48f)
    val tertiary = lerp(primary, Color.White, 0.14f)

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = accent,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onPrimary,
        background = CreamSurface,
        onBackground = OnLightText,
        surface = CreamCard,
        onSurface = OnLightText,
        surfaceVariant = lerp(primary, Color(0xFFF3F5F0), 0.90f),
        onSurfaceVariant = OnLightMuted,
        outline = lerp(primary, Color(0xFFD5DDD6), 0.78f),
        error = ErrorRed,
        onError = Color.White
    )
}

private fun buildDarkScheme(primary: Color, accent: Color): ColorScheme {
    val darkPrimary = lerp(accent, Color.White, 0.18f)
    val onPrimary = if (darkPrimary.luminance() > 0.45f) Color(0xFF1F1600) else Color.White
    val onSecondary = if (accent.luminance() > 0.45f) Color(0xFF241A00) else Color.White
    val bg = lerp(primary, Color(0xFF040A07), 0.86f)
    val card = lerp(primary, Color(0xFF07110C), 0.78f)
    val variant = lerp(primary, Color(0xFF0B1A12), 0.68f)
    val primaryContainer = lerp(primary, Color.Black, 0.35f)
    val secondaryContainer = lerp(accent, Color.Black, 0.62f)

    return darkColorScheme(
        primary = darkPrimary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = lerp(accent, Color.White, 0.55f),
        secondary = accent,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = lerp(accent, Color.White, 0.55f),
        tertiary = lerp(primary, Color.White, 0.25f),
        onTertiary = Color.White,
        background = bg,
        onBackground = OnDarkText,
        surface = card,
        onSurface = OnDarkText,
        surfaceVariant = variant,
        onSurfaceVariant = OnDarkMuted,
        outline = lerp(primary, Color(0xFF2B3B33), 0.55f),
        error = ErrorRedDark,
        onError = Color(0xFF690005)
    )
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AlaminQuranTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    branding: AppBrandingConfig = AppBrandingConfig(),
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val primaryColor = remember(branding.primaryColorHex) {
        parseHexColorOrNull(branding.primaryColorHex) ?: EmeraldPrimary
    }
    val accentColor = remember(branding.accentColorHex) {
        parseHexColorOrNull(branding.accentColorHex) ?: GoldPrimary
    }

    val colorScheme = remember(isDark, primaryColor, accentColor) {
        if (isDark) buildDarkScheme(primaryColor, accentColor)
        else buildLightScheme(primaryColor, accentColor)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
