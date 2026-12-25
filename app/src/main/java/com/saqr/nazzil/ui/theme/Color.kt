package com.saqr.nazzil.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// "Warm paper × ink" brand palette. Terracotta is the voice, deep teal the calm, saffron the spark.
val Paper = Color(0xFFF6F0E4)
val Cream = Color(0xFFFFF7EE)
val Ink = Color(0xFF1B1F1C)
val Terracotta = Color(0xFFD9512B)
val DeepTeal = Color(0xFF1E6B5C)
val Saffron = Color(0xFFE3A43B)
val SuccessGreen = Color(0xFF2F7D57)

val LightColors = lightColorScheme(
    primary = Color(0xFFD9512B),
    onPrimary = Color(0xFFFFF7EE),
    primaryContainer = Color(0xFFF8D9CB),
    onPrimaryContainer = Color(0xFF4A1607),
    secondary = Color(0xFF1E6B5C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDEBE3),
    onSecondaryContainer = Color(0xFF0B3A31),
    tertiary = Color(0xFFE3A43B),
    onTertiary = Color(0xFF2E1F00),
    tertiaryContainer = Color(0xFFFBE3B5),
    onTertiaryContainer = Color(0xFF4A3400),
    background = Color(0xFFF6F0E4),
    onBackground = Color(0xFF1B1F1C),
    surface = Color(0xFFFFFBF3),
    onSurface = Color(0xFF1B1F1C),
    surfaceVariant = Color(0xFFEDE4D3),
    onSurfaceVariant = Color(0xFF5D5E56),
    surfaceTint = Color(0xFFD9512B),
    inverseSurface = Color(0xFF303633),
    inverseOnSurface = Color(0xFFF1F1EC),
    inversePrimary = Color(0xFFFFB59D),
    outline = Color(0xFFB9AF9D),
    outlineVariant = Color(0xFFDDD3C2),
    scrim = Color(0xFF000000),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    surfaceBright = Color(0xFFFFFBF3),
    surfaceDim = Color(0xFFE0D8CA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF7EE),
    surfaceContainer = Color(0xFFF8F2E7),
    surfaceContainerHigh = Color(0xFFF2EBDF),
    surfaceContainerHighest = Color(0xFFECE4D7),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7A4D),
    onPrimary = Color(0xFF2A0D04),
    primaryContainer = Color(0xFF7A2E14),
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = Color(0xFF6FCBB5),
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFF1F4F45),
    onSecondaryContainer = Color(0xFFB5EFE0),
    tertiary = Color(0xFFF2BC5C),
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = Color(0xFF5A4400),
    onTertiaryContainer = Color(0xFFFFE0A3),
    background = Color(0xFF101513),
    onBackground = Color(0xFFF2EADB),
    surface = Color(0xFF171E1B),
    onSurface = Color(0xFFF2EADB),
    surfaceVariant = Color(0xFF232C28),
    onSurfaceVariant = Color(0xFFB8B7AA),
    surfaceTint = Color(0xFFFF7A4D),
    inverseSurface = Color(0xFFE2E3DD),
    inverseOnSurface = Color(0xFF171E1B),
    inversePrimary = Color(0xFFD9512B),
    outline = Color(0xFF4B544E),
    outlineVariant = Color(0xFF343D38),
    scrim = Color(0xFF000000),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceBright = Color(0xFF2E3632),
    surfaceDim = Color(0xFF101513),
    surfaceContainerLowest = Color(0xFF0B100E),
    surfaceContainerLow = Color(0xFF131A17),
    surfaceContainer = Color(0xFF1A211E),
    surfaceContainerHigh = Color(0xFF1E2723),
    surfaceContainerHighest = Color(0xFF28312C),
)

/** Brand-only tones that Material's scheme has no slot for. */
@Immutable
data class NazzilColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val pattern: Color,
    val hairline: Color,
    val scrimSoft: Color,
)

val LightNazzilColors = NazzilColors(
    success = Color(0xFF2F7D57),
    successContainer = Color(0xFFD3F0DE),
    onSuccessContainer = Color(0xFF0C3A25),
    warning = Color(0xFFE3A43B),
    warningContainer = Color(0xFFFBE3B5),
    onWarningContainer = Color(0xFF4A3400),
    accentSoft = Color(0xFFF5E1D7),
    onAccentSoft = Color(0xFF7A2C12),
    pattern = Color(0xFF1B1F1C),
    hairline = Color(0xFFDDD3C2),
    scrimSoft = Color(0xFF1B1F1C),
)

val DarkNazzilColors = NazzilColors(
    success = Color(0xFF7BD3A6),
    successContainer = Color(0xFF17402D),
    onSuccessContainer = Color(0xFFB6F2D2),
    warning = Color(0xFFF2BC5C),
    warningContainer = Color(0xFF4A3400),
    onWarningContainer = Color(0xFFFFE0A3),
    accentSoft = Color(0xFF3B2419),
    onAccentSoft = Color(0xFFFFD7C7),
    pattern = Color(0xFFF2EADB),
    hairline = Color(0xFF343D38),
    scrimSoft = Color(0xFF000000),
)

val LocalNazzilColors = staticCompositionLocalOf { LightNazzilColors }
