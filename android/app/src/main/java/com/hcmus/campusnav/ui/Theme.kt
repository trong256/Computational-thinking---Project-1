package com.hcmus.campusnav.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Authoritative VoiceNavigator brand colors extracted from Main.dc.html.
 */
object VoiceNavigatorBrandColors {
    val Primary = Color(0xFF1160E8)           // Vibrant Cobalt Blue (WCAG AA 5.1:1 on white)
    val Navy = Color(0xFF0A2463)              // Deep Navy (WCAG AAA 14.4:1 on white)
    val BackgroundTint = Color(0xFFEEF3FB)    // Soft Ice Blue Canvas Tint
    val DarkAccent = Color(0xFF8DBBFF)        // High-contrast Light Blue for Dark Theme (8.2:1 on Navy)
    val GradientStart = Color(0xFF0A35A8)     // Launcher Squircle Gradient Start
    val GradientEnd = Color(0xFF2A86FF)       // Launcher Squircle Gradient End
    val Secondary = Color(0xFF3B4A6B)         // Supporting Muted Navy
    val Muted = Color(0xFF5B6B8C)             // Border & Subtitle Neutral
    val SurfaceDarkAccent = Color(0xFFAFC4EA) // Dark Mode Secondary Neutral
}

/**
 * Material Design 3 Light Color Scheme for VoiceNavigator.
 */
val VoiceNavigatorLightColorScheme = lightColorScheme(
    primary = VoiceNavigatorBrandColors.Primary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FD),
    onPrimaryContainer = VoiceNavigatorBrandColors.Navy,
    secondary = VoiceNavigatorBrandColors.Secondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E7F1),
    onSecondaryContainer = VoiceNavigatorBrandColors.Navy,
    tertiary = Color(0xFF006C50),             // Campus Green for Arrival / Success Cues
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFA4F2CE),
    onTertiaryContainer = Color(0xFF002116),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8FAFD),
    onBackground = VoiceNavigatorBrandColors.Navy,
    surface = Color.White,
    onSurface = VoiceNavigatorBrandColors.Navy,
    surfaceVariant = VoiceNavigatorBrandColors.BackgroundTint,
    onSurfaceVariant = VoiceNavigatorBrandColors.Secondary,
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6D0),
)

/**
 * Material Design 3 Dark Color Scheme for VoiceNavigator.
 */
val VoiceNavigatorDarkColorScheme = darkColorScheme(
    primary = VoiceNavigatorPalette.Accent,
    onPrimary = VoiceNavigatorPalette.OnAccent,
    primaryContainer = VoiceNavigatorPalette.Raised,
    onPrimaryContainer = VoiceNavigatorPalette.Text,
    secondary = VoiceNavigatorPalette.Accent,
    onSecondary = Color(0xFF1B2F4E),
    secondaryContainer = VoiceNavigatorPalette.Raised,
    onSecondaryContainer = VoiceNavigatorPalette.Text,
    tertiary = Color(0xFF88D5B3),
    onTertiary = Color(0xFF003828),
    tertiaryContainer = Color(0xFF00513B),
    onTertiaryContainer = Color(0xFFA4F2CE),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = VoiceNavigatorPalette.Background,
    onBackground = VoiceNavigatorPalette.Text,
    surface = VoiceNavigatorPalette.Surface,
    onSurface = VoiceNavigatorPalette.Text,
    surfaceVariant = VoiceNavigatorPalette.Raised,
    onSurfaceVariant = VoiceNavigatorPalette.Muted,
    surfaceContainerHigh = VoiceNavigatorPalette.Surface,
    surfaceContainer = VoiceNavigatorPalette.Surface,
    outline = VoiceNavigatorPalette.ControlOutline,
    outlineVariant = VoiceNavigatorPalette.BorderDivider,
)

/**
 * Base font family for typography.
 * Uses system sans-serif fallback when Be Vietnam Pro font asset files are not locally bundled.
 */
val BrandFontFamily: FontFamily = FontFamily.SansSerif

/**
 * Explicit Vietnamese locale list attached to typography and spoken semantics
 * so Android TalkBack always selects the Vietnamese TTS voice instead of
 * switching to English on digits, single letters, or short syllables.
 */
val VietnameseLocaleList: LocaleList = LocaleList("vi-VN")

/**
 * VoiceNavigator Typography Scale.
 * Uses sp units exclusively for complete TalkBack and system font-scaling accessibility.
 */
val VoiceNavigatorTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp,
        localeList = VietnameseLocaleList,
    ),
    displayMedium = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        localeList = VietnameseLocaleList,
    ),
    displaySmall = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        localeList = VietnameseLocaleList,
    ),
    headlineLarge = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        localeList = VietnameseLocaleList,
    ),
    headlineMedium = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        localeList = VietnameseLocaleList,
    ),
    headlineSmall = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        localeList = VietnameseLocaleList,
    ),
    titleLarge = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        localeList = VietnameseLocaleList,
    ),
    titleMedium = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
        localeList = VietnameseLocaleList,
    ),
    titleSmall = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        localeList = VietnameseLocaleList,
    ),
    bodyLarge = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
        localeList = VietnameseLocaleList,
    ),
    bodyMedium = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp,
        localeList = VietnameseLocaleList,
    ),
    bodySmall = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        localeList = VietnameseLocaleList,
    ),
    labelLarge = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        localeList = VietnameseLocaleList,
    ),
    labelMedium = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
        localeList = VietnameseLocaleList,
    ),
    labelSmall = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
        localeList = VietnameseLocaleList,
    ),
)

/**
 * Shape tokens refined for a cleaner, modern, systematic feel:
 * - Input fields use 12dp corners. Voice actions use fully rounded ends.
 * - Grouped content uses 16dp outer corners.
 * - Micro containers & badges: 4-8dp
 */
val VoiceNavigatorShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/**
 * Shared dark palette for the campus screens, with separate fills for voice actions.
 */
object VoiceNavigatorPalette {
    val Background = Color(0xFF0F1923)
    val Surface = Color(0xFF172737)
    val Raised = Color(0xFF22384B)
    val Accent = Color(0xFFABC9F2)
    val Text = Color(0xFFF2F5FA)
    val Muted = Color(0xFFBDCADA)
    val BorderDivider = Color(0xFF3D5064)
    val ControlOutline = Color(0xFF73869E)
    val OnAccent = Color(0xFF132840)
    val PrimaryAction = Color(0xFF415F80)
    val OnPrimaryAction = Color.White
    val OutlinedAction = Color(0xFF1A2633)
    val Success = Color(0xFF76DDF0)
    val CautionContainer = Color(0xFF3E2800)
    val OnCautionContainer = Color(0xFFFFDDB0)
    val CautionBorder = Color(0xFF8F681E)
    val InfoContainer = Color(0xFF0E2F66)
    val OnInfoContainer = Color(0xFFDCE8FD)
    val InfoBorder = Color(0xFF3E6BB8)
}

val LocalVoiceNavigatorPalette = staticCompositionLocalOf { VoiceNavigatorPalette }

val MaterialTheme.voicePalette: VoiceNavigatorPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalVoiceNavigatorPalette.current

/**
 * Spacing design tokens based on an 8dp grid.
 */
data class VoiceNavigatorSpacing(
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    val huge: Dp = 48.dp,
)

val LocalSpacing = staticCompositionLocalOf { VoiceNavigatorSpacing() }

/**
 * Convenient accessor for spacing tokens: MaterialTheme.spacing.medium
 */
val MaterialTheme.spacing: VoiceNavigatorSpacing
    @Composable
    @ReadOnlyComposable
    get() = LocalSpacing.current

/**
 * Primary VoiceNavigator Theme composable.
 *
 * @param darkTheme Whether to render dark color scheme. Defaults to the approved navy theme.
 * @param dynamicColor Whether to use Android 12+ dynamic wallpaper colors.
 *                     Defaults to false to preserve strict brand identity compliance.
 */
@Composable
fun VoiceNavigatorTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> VoiceNavigatorDarkColorScheme
        else -> VoiceNavigatorLightColorScheme
    }

    CompositionLocalProvider(
        LocalSpacing provides VoiceNavigatorSpacing(),
        LocalVoiceNavigatorPalette provides VoiceNavigatorPalette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VoiceNavigatorTypography,
            shapes = VoiceNavigatorShapes,
            content = content,
        )
    }
}

/**
 * Backward-compatible alias for existing code referencing CampusNavTheme.
 */
@Composable
fun CampusNavTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    VoiceNavigatorTheme(
        darkTheme = darkTheme,
        dynamicColor = false,
        content = content,
    )
}
