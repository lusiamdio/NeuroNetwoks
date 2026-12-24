package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NeuroDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF03171B),
    primaryContainer = CyanDeep,
    onPrimaryContainer = BrightCyan,
    secondary = EmeraldAccent,
    onSecondary = Color(0xFF031912),
    secondaryContainer = Color(0xFF063022),
    onSecondaryContainer = EmeraldAccent,
    tertiary = GoldAccent,
    onTertiary = Color(0xFF1F1600),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceElevated,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceGlass,
    onSurfaceVariant = TextSecondary,
    outline = BorderWhiteStrong,
    outlineVariant = BorderWhiteSubtle,
    error = RedAccent,
    onError = Color.White,
    errorContainer = Color(0xFF3B0E0E),
    onErrorContainer = Color(0xFFFCA5A5)
)

val NeuroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NeuroNetWorksTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeuroDarkColorScheme,
        typography = AppTypography,
        shapes = NeuroShapes,
        content = content
    )
}
