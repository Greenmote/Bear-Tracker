package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppColorTheme
import com.example.data.preferences.DarkModePreference

private val WoodlandLightColorScheme = lightColorScheme(
    primary = WoodlandBrown,
    onPrimary = WoodlandOnBrown,
    primaryContainer = WoodlandBrownContainer,
    onPrimaryContainer = WoodlandOnBrownContainer,
    secondary = ForestGreen,
    onSecondary = ForestOnGreen,
    secondaryContainer = ForestGreenContainer,
    onSecondaryContainer = ForestOnGreenContainer,
    tertiary = HoneyAmber,
    onTertiary = HoneyOnAmber,
    tertiaryContainer = HoneyAmberContainer,
    onTertiaryContainer = HoneyOnAmberContainer,
    background = CreamBackground,
    onBackground = BarkInk,
    surface = CreamSurface,
    onSurface = BarkInk,
    surfaceVariant = CreamSurfaceContainer,
    onSurfaceVariant = BarkInkMuted,
    surfaceContainerLowest = CreamSurfaceContainerLowest,
    surfaceContainerLow = CreamSurfaceContainerLow,
    surfaceContainer = CreamSurfaceContainer,
    surfaceContainerHigh = CreamSurfaceContainerHigh,
    surfaceContainerHighest = CreamSurfaceContainerHighest,
    outline = TwigOutline,
    outlineVariant = TwigOutlineVariant,
    error = BerryError,
    onError = OnBerryError,
    errorContainer = BerryErrorContainer,
    onErrorContainer = OnBerryErrorContainer
)

private val WoodlandDarkColorScheme = darkColorScheme(
    primary = DarkWoodlandBrown,
    onPrimary = DarkWoodlandOnBrown,
    primaryContainer = DarkWoodlandBrownContainer,
    onPrimaryContainer = DarkWoodlandOnBrownContainer,
    secondary = DarkForestGreen,
    onSecondary = DarkForestOnGreen,
    secondaryContainer = DarkForestGreenContainer,
    onSecondaryContainer = DarkForestOnGreenContainer,
    tertiary = DarkHoneyAmber,
    onTertiary = DarkHoneyOnAmber,
    tertiaryContainer = DarkHoneyAmberContainer,
    onTertiaryContainer = DarkHoneyOnAmberContainer,
    background = NightPineBackground,
    onBackground = LanternCream,
    surface = NightPineSurface,
    onSurface = LanternCream,
    surfaceVariant = NightPineSurfaceContainer,
    onSurfaceVariant = LanternCreamMuted,
    surfaceContainerLowest = NightPineSurfaceContainerLowest,
    surfaceContainerLow = NightPineSurfaceContainerLow,
    surfaceContainer = NightPineSurfaceContainer,
    surfaceContainerHigh = NightPineSurfaceContainerHigh,
    surfaceContainerHighest = NightPineSurfaceContainerHighest,
    outline = DarkTwigOutline,
    outlineVariant = DarkTwigOutlineVariant,
    error = DarkBerryError,
    onError = DarkOnBerryError,
    errorContainer = DarkBerryErrorContainer,
    onErrorContainer = DarkOnBerryErrorContainer
)

// Moss & Pine palette — deep evergreen and cool sage lichen
private val MossPineLightColorScheme = lightColorScheme(
    primary = Color(0xFF23593A),
    onPrimary = Color(0xFFF6FBF6),
    primaryContainer = Color(0xFFC5E8D0),
    onPrimaryContainer = Color(0xFF0A2E1A),
    secondary = Color(0xFF52664E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6EBD0),
    onSecondaryContainer = Color(0xFF132211),
    tertiary = Color(0xFF7B5733),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF7DEC2),
    onTertiaryContainer = Color(0xFF331D08),
    background = Color(0xFFF5F8F3),
    onBackground = Color(0xFF19221A),
    surface = Color(0xFFF5F8F3),
    onSurface = Color(0xFF19221A),
    surfaceVariant = Color(0xFFE3ECE0),
    onSurfaceVariant = Color(0xFF475748),
    surfaceContainerLowest = Color(0xFFFCFDFB),
    surfaceContainerLow = Color(0xFFEDF3EA),
    surfaceContainer = Color(0xFFE4ECE0),
    surfaceContainerHigh = Color(0xFFD9E4D5),
    surfaceContainerHighest = Color(0xFFCEDBC9),
    outline = Color(0xFF768777),
    outlineVariant = Color(0xFFC2CFC0),
    error = BerryError,
    onError = OnBerryError,
    errorContainer = BerryErrorContainer,
    onErrorContainer = OnBerryErrorContainer
)

private val MossPineDarkColorScheme = darkColorScheme(
    primary = Color(0xFF8FD4A4),
    onPrimary = Color(0xFF0B381F),
    primaryContainer = Color(0xFF174F2F),
    onPrimaryContainer = Color(0xFFC5E8D0),
    secondary = Color(0xFFB5CFB0),
    onSecondary = Color(0xFF21351F),
    secondaryContainer = Color(0xFF384D35),
    onSecondaryContainer = Color(0xFFD6EBD0),
    tertiary = Color(0xFFE6BE91),
    onTertiary = Color(0xFF42290F),
    tertiaryContainer = Color(0xFF5C3E1E),
    onTertiaryContainer = Color(0xFFF7DEC2),
    background = Color(0xFF101712),
    onBackground = Color(0xFFE2ECE2),
    surface = Color(0xFF101712),
    onSurface = Color(0xFFE2ECE2),
    surfaceVariant = Color(0xFF1E2A21),
    onSurfaceVariant = Color(0xFFB3C3B4),
    surfaceContainerLowest = Color(0xFF0B110D),
    surfaceContainerLow = Color(0xFF17201A),
    surfaceContainer = Color(0xFF1D2820),
    surfaceContainerHigh = Color(0xFF27332A),
    surfaceContainerHighest = Color(0xFF313F35),
    outline = Color(0xFF7F9181),
    outlineVariant = Color(0xFF3A493D),
    error = DarkBerryError,
    onError = DarkOnBerryError,
    errorContainer = DarkBerryErrorContainer,
    onErrorContainer = DarkOnBerryErrorContainer
)

// Autumn Maple palette — roasted terracotta, maple leaf, warm oat
private val AutumnMapleLightColorScheme = lightColorScheme(
    primary = Color(0xFF9C4327),
    onPrimary = Color(0xFFFFFAF7),
    primaryContainer = Color(0xFFFCD9CC),
    onPrimaryContainer = Color(0xFF401305),
    secondary = Color(0xFF735A39),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF8E1C0),
    onSecondaryContainer = Color(0xFF2B1C08),
    tertiary = Color(0xFF3E6846),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCDE9D1),
    onTertiaryContainer = Color(0xFF102B16),
    background = Color(0xFFFDF7F2),
    onBackground = Color(0xFF2B1B15),
    surface = Color(0xFFFDF7F2),
    onSurface = Color(0xFF2B1B15),
    surfaceVariant = Color(0xFFF3E4DB),
    onSurfaceVariant = Color(0xFF6B5348),
    surfaceContainerLowest = Color(0xFFFFFCFA),
    surfaceContainerLow = Color(0xFFF9EFE8),
    surfaceContainer = Color(0xFFF2E5DC),
    surfaceContainerHigh = Color(0xFFEAD9CD),
    surfaceContainerHighest = Color(0xFFE2CEBF),
    outline = Color(0xFF997E71),
    outlineVariant = Color(0xFFDFC7BA),
    error = BerryError,
    onError = OnBerryError,
    errorContainer = BerryErrorContainer,
    onErrorContainer = OnBerryErrorContainer
)

private val AutumnMapleDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5B29A),
    onPrimary = Color(0xFF561D0A),
    primaryContainer = Color(0xFF7B2F17),
    onPrimaryContainer = Color(0xFFFCD9CC),
    secondary = Color(0xFFE0C29A),
    onSecondary = Color(0xFF402D12),
    secondaryContainer = Color(0xFF584225),
    onSecondaryContainer = Color(0xFFF8E1C0),
    tertiary = Color(0xFFA2D2AA),
    onTertiary = Color(0xFF14381C),
    tertiaryContainer = Color(0xFF274F2F),
    onTertiaryContainer = Color(0xFFCDE9D1),
    background = Color(0xFF1B120E),
    onBackground = Color(0xFFF5E6DF),
    surface = Color(0xFF1B120E),
    onSurface = Color(0xFFF5E6DF),
    surfaceVariant = Color(0xFF2E201A),
    onSurfaceVariant = Color(0xFFCDB5A9),
    surfaceContainerLowest = Color(0xFF140D0A),
    surfaceContainerLow = Color(0xFF241914),
    surfaceContainer = Color(0xFF2C1F1A),
    surfaceContainerHigh = Color(0xFF372822),
    surfaceContainerHighest = Color(0xFF43322B),
    outline = Color(0xFF9A8378),
    outlineVariant = Color(0xFF4F3D35),
    error = DarkBerryError,
    onError = DarkOnBerryError,
    errorContainer = DarkBerryErrorContainer,
    onErrorContainer = DarkOnBerryErrorContainer
)

// Misty Meadow palette — woodland creek slate, eucalyptus, soft stone
private val MistyMeadowLightColorScheme = lightColorScheme(
    primary = Color(0xFF2F5E6B),
    onPrimary = Color(0xFFF7FCFD),
    primaryContainer = Color(0xFFCBE7EF),
    onPrimaryContainer = Color(0xFF0A2A33),
    secondary = Color(0xFF46695B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE8DC),
    onSecondaryContainer = Color(0xFF0F2B20),
    tertiary = Color(0xFF7E5D43),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF4E0CE),
    onTertiaryContainer = Color(0xFF332010),
    background = Color(0xFFF5F8F9),
    onBackground = Color(0xFF192226),
    surface = Color(0xFFF5F8F9),
    onSurface = Color(0xFF192226),
    surfaceVariant = Color(0xFFE1EAEF),
    onSurfaceVariant = Color(0xFF4A5B62),
    surfaceContainerLowest = Color(0xFFFCFEFE),
    surfaceContainerLow = Color(0xFFECF2F4),
    surfaceContainer = Color(0xFFE4ECEF),
    surfaceContainerHigh = Color(0xFFD9E4E8),
    surfaceContainerHighest = Color(0xFFCFDCE1),
    outline = Color(0xFF768890),
    outlineVariant = Color(0xFFC2D0D6),
    error = BerryError,
    onError = OnBerryError,
    errorContainer = BerryErrorContainer,
    onErrorContainer = OnBerryErrorContainer
)

private val MistyMeadowDarkColorScheme = darkColorScheme(
    primary = Color(0xFF94CEDE),
    onPrimary = Color(0xFF0A3440),
    primaryContainer = Color(0xFF1D4B58),
    onPrimaryContainer = Color(0xFFCBE7EF),
    secondary = Color(0xFFA6D2C0),
    onSecondary = Color(0xFF143629),
    secondaryContainer = Color(0xFF2D4F42),
    onSecondaryContainer = Color(0xFFCDE8DC),
    tertiary = Color(0xFFE2BE9F),
    onTertiary = Color(0xFF422A16),
    tertiaryContainer = Color(0xFF5D412A),
    onTertiaryContainer = Color(0xFFF4E0CE),
    background = Color(0xFF101618),
    onBackground = Color(0xFFE2ECEF),
    surface = Color(0xFF101618),
    onSurface = Color(0xFFE2ECEF),
    surfaceVariant = Color(0xFF1E292D),
    onSurfaceVariant = Color(0xFFB3C3C9),
    surfaceContainerLowest = Color(0xFF0B1012),
    surfaceContainerLow = Color(0xFF172024),
    surfaceContainer = Color(0xFF1D282C),
    surfaceContainerHigh = Color(0xFF263338),
    surfaceContainerHighest = Color(0xFF313F45),
    outline = Color(0xFF7F9299),
    outlineVariant = Color(0xFF3A494F),
    error = DarkBerryError,
    onError = DarkOnBerryError,
    errorContainer = DarkBerryErrorContainer,
    onErrorContainer = DarkOnBerryErrorContainer
)

// Honey & Birch palette — warm golden honey, birch bark, deep olive
private val HoneyBirchLightColorScheme = lightColorScheme(
    primary = Color(0xFF8C5D16),
    onPrimary = Color(0xFFFFFBF4),
    primaryContainer = Color(0xFFFCE3B4),
    onPrimaryContainer = Color(0xFF362100),
    secondary = Color(0xFF5C6839),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0ECBE),
    onSecondaryContainer = Color(0xFF1D2408),
    tertiary = Color(0xFF7A4E2D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6DFCA),
    onTertiaryContainer = Color(0xFF351B07),
    background = Color(0xFFFDF9F0),
    onBackground = Color(0xFF262015),
    surface = Color(0xFFFDF9F0),
    onSurface = Color(0xFF262015),
    surfaceVariant = Color(0xFFF1E8D5),
    onSurfaceVariant = Color(0xFF625742),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = Color(0xFFF8F1E3),
    surfaceContainer = Color(0xFFF1E8D7),
    surfaceContainerHigh = Color(0xFFE9DEC9),
    surfaceContainerHighest = Color(0xFFE1D5BC),
    outline = Color(0xFF8E816B),
    outlineVariant = Color(0xFFD8CCB6),
    error = BerryError,
    onError = OnBerryError,
    errorContainer = BerryErrorContainer,
    onErrorContainer = OnBerryErrorContainer
)

private val HoneyBirchDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF0C273),
    onPrimary = Color(0xFF472C00),
    primaryContainer = Color(0xFF694306),
    onPrimaryContainer = Color(0xFFFCE3B4),
    secondary = Color(0xFFC4D29A),
    onSecondary = Color(0xFF2B3411),
    secondaryContainer = Color(0xFF424D22),
    onSecondaryContainer = Color(0xFFE0ECBE),
    tertiary = Color(0xFFE8BC96),
    onTertiary = Color(0xFF45240A),
    tertiaryContainer = Color(0xFF5F391D),
    onTertiaryContainer = Color(0xFFF6DFCA),
    background = Color(0xFF18140D),
    onBackground = Color(0xFFF2EADA),
    surface = Color(0xFF18140D),
    onSurface = Color(0xFFF2EADA),
    surfaceVariant = Color(0xFF2B2419),
    onSurfaceVariant = Color(0xFFC7BCA6),
    surfaceContainerLowest = Color(0xFF120F09),
    surfaceContainerLow = Color(0xFF221C13),
    surfaceContainer = Color(0xFF292218),
    surfaceContainerHigh = Color(0xFF342C20),
    surfaceContainerHighest = Color(0xFF403628),
    outline = Color(0xFF948872),
    outlineVariant = Color(0xFF4B4232),
    error = DarkBerryError,
    onError = DarkOnBerryError,
    errorContainer = DarkBerryErrorContainer,
    onErrorContainer = DarkOnBerryErrorContainer
)

val WoodlandShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

data class ThemeSwatchPreview(
    val primary: Color,
    val secondary: Color,
    val surface: Color
)

@Composable
fun previewColorsFor(theme: AppColorTheme, darkTheme: Boolean): ThemeSwatchPreview {
    val scheme = resolveColorScheme(theme, darkTheme)
    return ThemeSwatchPreview(
        primary = scheme.primary,
        secondary = scheme.secondary,
        surface = scheme.primaryContainer
    )
}

@Composable
fun resolveColorScheme(theme: AppColorTheme, darkTheme: Boolean): ColorScheme {
    val context = LocalContext.current
    return when (theme) {
        AppColorTheme.DYNAMIC_WALLPAPER -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) WoodlandDarkColorScheme else WoodlandLightColorScheme
            }
        }
        AppColorTheme.WOODLAND -> if (darkTheme) WoodlandDarkColorScheme else WoodlandLightColorScheme
        AppColorTheme.MOSS_PINE -> if (darkTheme) MossPineDarkColorScheme else MossPineLightColorScheme
        AppColorTheme.AUTUMN_MAPLE -> if (darkTheme) AutumnMapleDarkColorScheme else AutumnMapleLightColorScheme
        AppColorTheme.MISTY_MEADOW -> if (darkTheme) MistyMeadowDarkColorScheme else MistyMeadowLightColorScheme
        AppColorTheme.HONEY_BIRCH -> if (darkTheme) HoneyBirchDarkColorScheme else HoneyBirchLightColorScheme
    }
}

@Composable
fun BearTrackerTheme(
    colorTheme: AppColorTheme = AppColorTheme.WOODLAND,
    darkModePreference: DarkModePreference = DarkModePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (darkModePreference) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }
    val colorScheme = resolveColorScheme(colorTheme, darkTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = WoodlandShapes,
        content = content
    )
}
