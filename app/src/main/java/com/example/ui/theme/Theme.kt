package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

@Immutable
data class PermScopeStatusColors(
    val connectedBg: Color,
    val connectedFg: Color,
    val connectedAccent: Color,
    val warningBg: Color,
    val warningFg: Color,
    val lockedBg: Color,
    val lockedFg: Color,
    val dangerBg: Color,
    val dangerFg: Color,
    val codeBg: Color,
    val codeBorder: Color,
    val codeComment: Color,
    val codeCommand: Color,
    val codeKeyword: Color,
)

private val LightStatusColors = PermScopeStatusColors(
    connectedBg = TealSecondaryContainer,
    connectedFg = OnTealSecondaryContainer,
    connectedAccent = TealSecondary,
    warningBg = AmberContainer,
    warningFg = AmberText,
    lockedBg = LockedSlateContainer,
    lockedFg = LockedSlateText,
    dangerBg = ErrorRedContainer,
    dangerFg = ErrorRed,
    codeBg = CodeWellBackground,
    codeBorder = CodeWellBorder,
    codeComment = CodeCommentText,
    codeCommand = CodeCommandText,
    codeKeyword = CodeKeywordText,
)

private val DarkStatusColors = PermScopeStatusColors(
    connectedBg = DarkTealSecondaryContainer,
    connectedFg = DarkOnTealSecondaryContainer,
    connectedAccent = DarkTealSecondary,
    warningBg = DarkAmberContainer,
    warningFg = DarkAmberText,
    lockedBg = DarkLockedSlateContainer,
    lockedFg = DarkLockedSlateText,
    dangerBg = DarkErrorRedContainer,
    dangerFg = DarkErrorRed,
    codeBg = DarkCodeWellBackground,
    codeBorder = DarkCodeWellBorder,
    codeComment = DarkCodeCommentText,
    codeCommand = DarkCodeCommandText,
    codeKeyword = DarkCodeKeywordText,
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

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

private val PermScopeDarkColorScheme = darkColorScheme(
    primary = DarkCobaltPrimary,
    onPrimary = DarkOnCobaltPrimary,
    primaryContainer = DarkCobaltPrimaryContainer,
    onPrimaryContainer = DarkOnCobaltPrimaryContainer,
    secondary = DarkTealSecondary,
    onSecondary = DarkOnTealSecondary,
    secondaryContainer = DarkTealSecondaryContainer,
    onSecondaryContainer = DarkOnTealSecondaryContainer,
    tertiary = DarkSlateTertiary,
    onTertiary = DarkOnSlateTertiary,
    tertiaryContainer = DarkSlateTertiaryContainer,
    onTertiaryContainer = DarkOnSlateTertiaryContainer,
    background = DarkCanvasBackground,
    onBackground = DarkInkOnBackground,
    surface = DarkCardSurface,
    onSurface = DarkInkOnSurface,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkMutedOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkHairlineOutline,
    outlineVariant = DarkSoftOutlineVariant,
    error = DarkErrorRed,
    onError = DarkOnErrorRed,
    errorContainer = DarkErrorRedContainer,
    onErrorContainer = DarkOnErrorRedContainer,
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
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalStatusColors provides if (isDark) DarkStatusColors else LightStatusColors,
    ) {
        MaterialTheme(
            colorScheme = if (isDark) PermScopeDarkColorScheme else PermScopeLightColorScheme,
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
