package com.junkfood.seal.ui.page.tools

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.junkfood.seal.ui.common.LocalDarkTheme

/**
 * Shared semantic colours for More Tools screens. Surfaces, text and brand accents
 * are resolved from KirinDL's active Material 3 scheme, including seed, dynamic,
 * custom and gradient-dark palettes.
 */
object ToolColors {
    val Warning = Color(0xFFF59E0B)
    val Success = Color(0xFF22C55E)
}

@Composable
fun rememberToolGradientBrush(): Brush {
    val scheme = MaterialTheme.colorScheme
    val start = scheme.primary
    val end = scheme.tertiary
    return remember(start, end) {
        Brush.horizontalGradient(colors = listOf(start, end))
    }
}

@Immutable
data class ToolPalette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val primary: Color,
    val onPrimary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chipSelectedBg: Color,
    val chipSelectedBorder: Color,
    val chipUnselectedBorder: Color,
    val warning: Color,
    val error: Color,
    val success: Color,
    val isDarkMode: Boolean,
)

@Composable
fun rememberToolPalette(): ToolPalette {
    val isDarkMode = LocalDarkTheme.current.isDarkTheme()
    val scheme = MaterialTheme.colorScheme
    return ToolPalette(
        background = scheme.background,
        surface = scheme.surface,
        surfaceVariant = scheme.surfaceVariant,
        border = scheme.outlineVariant,
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        textPrimary = scheme.onSurface,
        textSecondary = scheme.onSurfaceVariant,
        chipSelectedBg = scheme.primaryContainer,
        chipSelectedBorder = scheme.primary,
        chipUnselectedBorder = scheme.outlineVariant,
        warning = ToolColors.Warning,
        error = scheme.error,
        success = ToolColors.Success,
        isDarkMode = isDarkMode,
    )
}
