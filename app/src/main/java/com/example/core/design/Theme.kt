package com.example.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val IdamLightColorScheme = lightColorScheme(
    primary = IdamForestGreen,
    onPrimary = Color.White,
    primaryContainer = IdamSageContainer,
    onPrimaryContainer = IdamForestGreen,
    secondary = IdamPrimaryGreen,
    onSecondary = Color.White,
    secondaryContainer = IdamSage,
    onSecondaryContainer = IdamForestGreen,
    tertiary = IdamWarmOrange,
    onTertiary = Color(0xFF281900),
    tertiaryContainer = IdamOrangeContainer,
    onTertiaryContainer = Color(0xFF422A00),
    background = IdamWarmOffWhite,
    onBackground = IdamLightOnBackground,
    surface = IdamLightSurface,
    onSurface = IdamLightOnBackground,
    surfaceVariant = IdamLightSurfaceVariant,
    onSurfaceVariant = IdamLightOnSurfaceVariant,
    outline = IdamLightOutline,
    error = IdamErrorRed,
    errorContainer = IdamErrorContainer
)

private val IdamDarkColorScheme = darkColorScheme(
    primary = IdamDarkPrimary,
    onPrimary = Color(0xFF063829),
    primaryContainer = Color(0xFF1F4E3F),
    onPrimaryContainer = Color(0xFFA8EFD0),
    secondary = IdamDarkSecondary,
    onSecondary = Color(0xFF1D3326),
    secondaryContainer = Color(0xFF2A4537),
    onSecondaryContainer = IdamSageContainer,
    tertiary = IdamDarkTertiary,
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = Color(0xFF5A3A00),
    onTertiaryContainer = IdamOrangeContainer,
    background = IdamDarkBackground,
    onBackground = IdamDarkOnBackground,
    surface = IdamDarkSurface,
    onSurface = IdamDarkOnBackground,
    surfaceVariant = IdamDarkSurfaceVariant,
    onSurfaceVariant = IdamDarkOnSurfaceVariant,
    outline = IdamDarkOutline,
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
)

val IdamShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalAppStrings = staticCompositionLocalOf { IdamStringsEn }
val LocalLanguageCode = staticCompositionLocalOf { "en" }

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun IdamTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    languageCode: String = "en",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) IdamDarkColorScheme else IdamLightColorScheme
    val strings = if (languageCode == "ml") IdamStringsMl else IdamStringsEn

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLanguageCode provides languageCode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = idamTypography(isMalayalam = languageCode == "ml"),
            shapes = IdamShapes,
            content = content
        )
    }
}
