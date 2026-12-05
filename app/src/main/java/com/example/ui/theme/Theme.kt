package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SchoolSemanticColors(
    val cardSurface: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val successAccent: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warningAccent: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val errorAccent: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val unreadNoticeBg: Color,
    val headerGradient: List<Color>,
    val splashGradient: List<Color>,
    val purplePillBg: Color,
    val purplePillFg: Color
)

private val LightSchoolColors = SchoolSemanticColors(
    cardSurface = CardWhiteSurface,
    infoContainer = TealContainer,
    onInfoContainer = OnTealContainer,
    successAccent = EmeraldSuccess,
    successContainer = EmeraldContainer,
    onSuccessContainer = OnEmeraldContainer,
    warningAccent = MarigoldTertiary,
    warningContainer = MarigoldContainer,
    onWarningContainer = OnMarigoldContainer,
    errorAccent = CoralError,
    errorContainer = CoralContainer,
    onErrorContainer = OnCoralContainer,
    unreadNoticeBg = UnreadNoticeLight,
    headerGradient = listOf(TerracottaDark, TerracottaPrimary, MarigoldTertiary),
    splashGradient = listOf(TerracottaDark, TerracottaPrimary, MarigoldTertiary),
    purplePillBg = Color(0xFFEDE7F6),
    purplePillFg = Color(0xFF311B92)
)

private val DarkSchoolColors = SchoolSemanticColors(
    cardSurface = DarkCardSurface,
    infoContainer = DarkSecondaryContainer,
    onInfoContainer = OnDarkSecondaryContainer,
    successAccent = DarkSuccess,
    successContainer = DarkSuccessContainer,
    onSuccessContainer = OnDarkSuccessContainer,
    warningAccent = DarkTertiary,
    warningContainer = DarkTertiaryContainer,
    onWarningContainer = OnDarkTertiaryContainer,
    errorAccent = DarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = OnDarkErrorContainer,
    unreadNoticeBg = UnreadNoticeDark,
    headerGradient = listOf(Color(0xFF6B2404), Color(0xFF8C3206), Color(0xFF7D4200)),
    splashGradient = listOf(Color(0xFF521902), Color(0xFF7D2800), Color(0xFF6B3800)),
    purplePillBg = Color(0xFF3A2A63),
    purplePillFg = Color(0xFFECE4FF)
)

val LocalSchoolColors = staticCompositionLocalOf { LightSchoolColors }

object SchoolTheme {
    val colors: SchoolSemanticColors
        @Composable get() = LocalSchoolColors.current
}

private val SchoolLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = OnTealContainer,
    tertiary = MarigoldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = OnMarigoldContainer,
    background = CreamBackground,
    onBackground = TextPrimary,
    surface = ParchmentSurface,
    onSurface = TextPrimary,
    surfaceVariant = SoftWarmSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = WarmOutline,
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralContainer,
    onErrorContainer = OnCoralContainer
)

private val SchoolDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = OnDarkPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = OnDarkPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = OnDarkSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = OnDarkSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = OnDarkTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = OnDarkTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = DarkError,
    onError = OnDarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = OnDarkErrorContainer
)

private val SchoolShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun RadharaniSchoolTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SchoolDarkColorScheme else SchoolLightColorScheme
    val semanticColors = if (darkTheme) DarkSchoolColors else LightSchoolColors

    CompositionLocalProvider(LocalSchoolColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = SchoolShapes,
            content = content
        )
    }
}
