package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Signature Deep Emerald Glass Theme (#0F3D28 -> #184E35)
private val EmeraldGlassScheme = darkColorScheme(
    primary = EmeraldBrightPill,
    onPrimary = Color(0xFF052E16),
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = Color.White,
    secondary = GlossyOrangeBottom,
    onSecondary = Color.White,
    secondaryContainer = SoftGoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = PondTeal,
    onTertiary = Color.White,
    tertiaryContainer = SoftTealContainer,
    onTertiaryContainer = OnTealContainer,
    background = EmeraldDeepBg,
    onBackground = AgroTextPrimary,
    surface = Color(0xFF154730),
    onSurface = AgroTextPrimary,
    surfaceVariant = Color(0xFF1E5B3E),
    onSurfaceVariant = AgroTextSecondary,
    surfaceContainerLowest = Color(0xFF0C2E1F),
    surfaceContainerLow = Color(0xFF113A27),
    surfaceContainer = Color(0xFF14422C),
    surfaceContainerHigh = Color(0xFF184D34),
    surfaceContainerHighest = Color(0xFF1E5B3E),
    outline = GlassBorder,
    outlineVariant = GlassBorderSoft,
    error = AgroError,
    onError = Color.White,
    errorContainer = AgroErrorSoft,
    onErrorContainer = Color(0xFFFECACA)
)

// Deeper Midnight Emerald Glass Theme (toggleable Dark mode)
private val MidnightEmeraldScheme = darkColorScheme(
    primary = EmeraldBrightPill,
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF12422B),
    onPrimaryContainer = Color.White,
    secondary = GlossyOrangeBottom,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF5A370A),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = PondCyanLight,
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF164E63),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = EmeraldMidnightTop,
    onBackground = AgroTextPrimary,
    surface = Color(0xFF0D2D1E),
    onSurface = AgroTextPrimary,
    surfaceVariant = Color(0xFF143E2B),
    onSurfaceVariant = AgroTextSecondary,
    surfaceContainerLowest = Color(0xFF061A11),
    surfaceContainerLow = Color(0xFF0A2418),
    surfaceContainer = Color(0xFF0D2D1E),
    surfaceContainerHigh = Color(0xFF123826),
    surfaceContainerHighest = Color(0xFF174530),
    outline = GlassBorder,
    outlineVariant = GlassBorderSoft,
    error = AgroError,
    onError = Color.White,
    errorContainer = AgroErrorSoft,
    onErrorContainer = Color(0xFFFECACA)
)

val AgroShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AgroBanglaTheme(
    darkTheme: Boolean = false,
    useBengaliFont: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) MidnightEmeraldScheme else EmeraldGlassScheme,
        typography = buildAgroTypography(useBengaliFont),
        shapes = AgroShapes
    ) {
        // Ensure default content color is always crisp white across transparent Scaffold/glass Surfaces
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}
