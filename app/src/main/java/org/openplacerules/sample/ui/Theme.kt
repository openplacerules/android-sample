package org.openplacerules.sample.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandOrange = Color(0xFFEA580C)
val RuleProhibited = Color(0xFFB91C1C)
val RuleRestricted = Color(0xFFB45309)
val RuleAllowed = Color(0xFF15803D)
val RuleNotStated = Color(0xFF6B7280)

private val Light = lightColorScheme(
    primary = BrandOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF7C2D12),
    secondary = Color(0xFF9A3412),
    background = Color(0xFFFFFBF7),
    surface = Color(0xFFFFFBF7),
    surfaceVariant = Color(0xFFF5EDE6),
    surfaceContainerHighest = Color(0xFFF3EAE2),
    surfaceContainerHigh = Color(0xFFF7EFE9),
    surfaceContainer = Color(0xFFFAF3EE),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFB923C),
    onPrimary = Color(0xFF431407),
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFFDBA74),
)

@Composable
fun PlaceRulesTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
