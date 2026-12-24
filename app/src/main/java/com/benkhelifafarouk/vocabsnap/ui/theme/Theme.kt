package com.benkhelifafarouk.vocabsnap.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VocabSnapDarkColors = darkColorScheme(
    primary = Mint,
    onPrimary = OnMint,
    primaryContainer = MintContainer,
    onPrimaryContainer = OnMintContainer,
    inversePrimary = ColorTokens.InverseMint,
    secondary = Amber,
    onSecondary = OnAmber,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = Lavender,
    onTertiary = OnLavender,
    tertiaryContainer = LavenderContainer,
    onTertiaryContainer = OnLavenderContainer,
    background = Ink,
    onBackground = TextPrimary,
    surface = Night,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMid,
    onSurfaceVariant = TextSecondary,
    surfaceTint = Mint,
    inverseSurface = ColorTokens.InverseSurface,
    inverseOnSurface = ColorTokens.InverseOnSurface,
    error = Coral,
    onError = OnCoral,
    errorContainer = CoralContainer,
    onErrorContainer = OnCoralContainer,
    outline = Outline,
    outlineVariant = OutlineVariant,
    scrim = ColorTokens.Scrim,
    surfaceBright = SurfaceHighest,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceMid,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
)

private object ColorTokens {
    val InverseMint = androidx.compose.ui.graphics.Color(0xFF9DEBD7)
    val InverseSurface = androidx.compose.ui.graphics.Color(0xFFE4E9F2)
    val InverseOnSurface = androidx.compose.ui.graphics.Color(0xFF1A2233)
    val Scrim = androidx.compose.ui.graphics.Color(0xFF000000)
}

val VocabSnapShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

/** Dark-first Material 3 theme. The app intentionally ships one polished dark look. */
@Composable
fun VocabSnapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VocabSnapDarkColors,
        typography = VocabSnapTypography,
        shapes = VocabSnapShapes,
        content = content,
    )
}
