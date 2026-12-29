package com.geomineral.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GeoEmeraldDark = Color(0xFF1B4332)
val GeoEmerald = Color(0xFF2D6A4F)
val GeoSage = Color(0xFF52B788)
val GeoMintLight = Color(0xFFD8F3DC)
val GeoAmber = Color(0xFFD97706)
val GeoAmberLight = Color(0xFFFEF3C7)
val GeoSurface = Color(0xFFF5F7F6)
val GeoCardBg = Color(0xFFFFFFFF)
val GeoSlateText = Color(0xFF1E293B)
val GeoMutedText = Color(0xFF64748B)
val GeoBlue = Color(0xFF1D4ED8)
val GeoBlueLight = Color(0xFFDBEAFE)

private val GeoColorScheme = lightColorScheme(
    primary = GeoEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = GeoMintLight,
    onPrimaryContainer = GeoEmeraldDark,
    secondary = GeoEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F4EA),
    onSecondaryContainer = GeoEmeraldDark,
    tertiary = GeoAmber,
    onTertiary = Color.White,
    background = GeoSurface,
    onBackground = GeoSlateText,
    surface = GeoCardBg,
    onSurface = GeoSlateText,
    surfaceVariant = Color(0xFFE9EFEC),
    onSurfaceVariant = GeoMutedText,
    outline = Color(0xFFCBD5E1)
)

@Composable
fun GeoMineralTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GeoColorScheme,
        content = content
    )
}
