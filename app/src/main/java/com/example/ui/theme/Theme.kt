package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PermScopeStatusColors(
    val connectedBg: Color = TealSecondaryContainer,
    val connectedFg: Color = OnTealSecondaryContainer,
    val connectedAccent: Color = TealSecondary,
    val warningBg: Color = AmberContainer,
    val warningFg: Color = AmberText,
    val lockedBg: Color = LockedSlateContainer,
    val lockedFg: Color = LockedSlateText,
    val dangerBg: Color = ErrorRedContainer,
    val dangerFg: Color = ErrorRed,
    val codeBg: Color = CodeWellBackground,
    val codeBorder: Color = CodeWellBorder,
    val codeComment: Color = CodeCommentText,
    val codeCommand: Color = CodeCommandText,
    val codeKeyword: Color = CodeKeywordText,
)

val LocalStatusColors = staticCompositionLocalOf { PermScopeStatusColors() }

private val PermScopeLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = OnCobaltPrimary,
    primaryContainer = CobaltPrimaryContainer,
    onPrimaryContainer = OnCobaltPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = OnTealSecondary,
    secondaryContainer = TealSecondaryContainer,
    onSecondaryContainer = OnTealSecondaryContainer,
    tertiary = SlateTertiary,
    onTertiary = OnSlateTertiary,
    tertiaryContainer = SlateTertiaryContainer,
    onTertiaryContainer = OnSlateTertiaryContainer,
    background = PaperBackground,
    onBackground = InkOnBackground,
    surface = CrispSurface,
    onSurface = InkOnSurface,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = MutedOnSurfaceVariant,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = HairlineOutline,
    outlineVariant = SoftOutlineVariant,
    error = ErrorRed,
    onError = OnErrorRed,
    errorContainer = ErrorRedContainer,
    onErrorContainer = OnErrorRedContainer,
)

val PermScopeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun PermScopeTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalStatusColors provides PermScopeStatusColors()
    ) {
        MaterialTheme(
            colorScheme = PermScopeLightColorScheme,
            typography = PermScopeTypography,
            shapes = PermScopeShapes,
            content = content,
        )
    }
}

object PermScopeTokens {
    val status: PermScopeStatusColors
        @Composable get() = LocalStatusColors.current
}
